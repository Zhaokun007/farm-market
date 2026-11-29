<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getGoodsDetail, getGoodsList } from '@/api/goods'
import { addToCart } from '@/api/cart'
import { addMessage, getMessageList } from '@/api/message'
import { useUserStore } from '@/store/user'
import { roleLabel } from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const CATEGORY_COVERS = {
  果蔬: '/images/category/category-fruit-veg.webp',
  粮油: '/images/category/category-grain-oil.webp',
  畜禽: '/images/category/category-livestock.webp',
  干货: '/images/category/category-dried.webp',
  水产: '/images/category/category-seafood.webp',
  茶叶: '/images/category/category-tea.webp',
  花卉: '/images/category/category-flower.webp',
  蜂蜜: '/images/category/category-honey.webp'
}

const goodsId = computed(() => Number(route.params.id))
const goods = ref(null)
const loading = ref(false)
const notFound = ref(false)
const loadError = ref('')

const activeImageIndex = ref(0)
const relatedGoods = ref([])
const relatedLoading = ref(false)

const galleryImages = computed(() => {
  if (!goods.value) return []
  const candidates = [
    { src: goods.value.imageUrl, label: '商品图' },
    { src: CATEGORY_COVERS[goods.value.categoryName], label: '分类场景' },
    {
      src:
        goods.value.categoryName === '果蔬'
          ? '/images/category/scene-orchard.webp'
          : '/images/banner/banner-01-farmland-dawn.webp',
      label: '产地实景'
    }
  ]
  const seen = new Set()
  return candidates.filter((item) => {
    if (!item.src || seen.has(item.src)) return false
    seen.add(item.src)
    return true
  })
})

const activeImage = computed(
  () => galleryImages.value[activeImageIndex.value] || galleryImages.value[0] || null
)

const messages = ref([])
const messagesLoading = ref(false)
const messageDraft = ref('')
const submitting = ref(false)

const num = ref(1)
const adding = ref(false)

const stockMax = computed(() => Math.max(goods.value?.stock ?? 0, 1))
const lowStock = computed(
  () => Boolean(goods.value && goods.value.stock > 0 && goods.value.stock <= 10)
)

// 加载商品详情，成功后拉取留言和同类推荐。
async function loadGoods() {
  loading.value = true
  loadError.value = ''
  notFound.value = false
  activeImageIndex.value = 0
  try {
    const data = await getGoodsDetail(goodsId.value, { silent: true })
    goods.value = data
    num.value = 1
    loadMessages()
    loadRelated(data)
  } catch (e) {
    goods.value = null
    relatedGoods.value = []
    const message = String(e?.message || '')
    if (/商品不存在|已下架/.test(message)) {
      notFound.value = true
    } else {
      loadError.value = message || '商品加载失败，请稍后重试'
    }
  } finally {
    loading.value = false
  }
}

// 按分类加载销量前 6 的同类商品并排除当前商品。
async function loadRelated(data) {
  relatedGoods.value = []
  if (!data?.categoryId) return
  relatedLoading.value = true
  try {
    const page = await getGoodsList(
      { pageNum: 1, pageSize: 6, categoryId: data.categoryId, sortBy: 'sales' },
      { silent: true }
    )
    relatedGoods.value = ((page && page.records) || [])
      .filter((item) => item.id !== data.id)
      .slice(0, 4)
  } catch (e) {
    relatedGoods.value = []
  } finally {
    relatedLoading.value = false
  }
}

// 首次挂载时加载商品详情。
onMounted(loadGoods)

// 商品 id 变化时回到顶部并重新加载详情。
watch(goodsId, (id, oldId) => {
  if (!id || id === oldId) return
  window.scrollTo({ top: 0, behavior: 'smooth' })
  loadGoods()
})

// 切换当前展示的图片。
function selectImage(index) {
  activeImageIndex.value = index
}

// 加载商品留言。
async function loadMessages() {
  messagesLoading.value = true
  try {
    const data = await getMessageList(goodsId.value, { silent: true })
    messages.value = Array.isArray(data) ? data : []
  } catch (e) {
    messages.value = []
  } finally {
    messagesLoading.value = false
  }
}

// 跳转登录页并带上当前页面地址。
function goLogin() {
  router.push({ name: 'Login', query: { redirect: route.fullPath } })
}

// 校验登录和买家身份后加入购物车。
async function handleAddToCart() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录买家账号')
    goLogin()
    return
  }
  if (!userStore.isBuyer) {
    ElMessage.info('只有买家账号可以加入购物车')
    return
  }
  if (!goods.value || goods.value.stock <= 0) return

  adding.value = true
  try {
    await addToCart({ goodsId: goods.value.id, num: num.value })
    ElMessage.success(`已将 ${num.value} ${goods.value.unit}加入购物车`)
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    adding.value = false
  }
}

// 校验登录、买家身份和内容后发布留言。
async function submitMessage() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录买家账号')
    goLogin()
    return
  }
  if (!userStore.isBuyer) {
    ElMessage.info('只有买家账号可以留言')
    return
  }

  const content = messageDraft.value.trim()
  if (!content) {
    ElMessage.warning('请输入留言内容')
    return
  }

  submitting.value = true
  try {
    await addMessage({ goodsId: goodsId.value, content })
    ElMessage.success('留言已发布')
    messageDraft.value = ''
    await loadMessages()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="app-container page goods-detail-page">
    <div class="detail-crumb">
      <div class="detail-crumb__path">
        <router-link to="/goods">全部商品</router-link>
        <span>/</span>
        <router-link
          v-if="goods"
          :to="{ name: 'GoodsList', query: { categoryId: goods.categoryId } }"
        >
          {{ goods.categoryName }}
        </router-link>
        <span v-if="goods">/</span>
        <span class="detail-crumb__current">{{ goods?.goodsName || '商品详情' }}</span>
      </div>
      <el-button text @click="router.back()">← 返回</el-button>
    </div>

    <div v-loading="loading" class="detail-wrap">
      <template v-if="goods">
        <section class="detail-main">
          <div class="detail-gallery">
            <div class="detail-media">
              <el-image
                class="detail-media__image"
                :src="resolveImageUrl(activeImage?.src || '')"
                :alt="goods.goodsName"
                fit="cover"
              >
                <template #error>
                  <div class="detail-media__placeholder">
                    <strong>{{ goods.goodsName.slice(0, 1) }}</strong>
                    <small>暂无商品图片</small>
                  </div>
                </template>
              </el-image>
              <span v-if="goods.stock <= 0" class="detail-media__soldout">已售罄</span>
              <span class="detail-media__caption">{{ activeImage?.label || '商品图' }}</span>
            </div>

            <div class="detail-thumbs">
              <button
                v-for="(image, index) in galleryImages"
                :key="image.src"
                type="button"
                class="detail-thumb"
                :class="{ 'is-active': index === activeImageIndex }"
                @click="selectImage(index)"
              >
                <el-image :src="resolveImageUrl(image.src)" fit="cover">
                  <template #error>
                    <span class="detail-thumb__placeholder">{{ goods.goodsName.slice(0, 1) }}</span>
                  </template>
                </el-image>
                <span class="detail-thumb__label">{{ image.label }}</span>
              </button>
            </div>
          </div>

          <div class="detail-info">
            <div class="detail-tags">
              <el-tag type="success" effect="plain">{{ goods.categoryName }}</el-tag>
              <el-tag type="success" effect="plain">产地直供</el-tag>
              <el-tag v-if="goods.stock <= 0" type="danger" effect="plain">已售罄</el-tag>
            </div>

            <h1 class="detail-title">{{ goods.goodsName }}</h1>
            <p class="detail-meta">
              产地 {{ goods.origin || '—' }} · 农户 {{ goods.farmerName }} · 已售
              {{ goods.sales ?? 0 }} {{ goods.unit }}
            </p>

            <div class="detail-price">
              ¥{{ formatMoney(goods.price) }}<small>/{{ goods.unit }}</small>
            </div>

            <div class="detail-stock" :class="{ 'is-low': lowStock }">
              <span>{{ goods.stock > 0 ? `库存 ${goods.stock} ${goods.unit}` : '已售罄' }}</span>
              <small v-if="lowStock">库存紧张，先到先得</small>
            </div>

            <div class="detail-buy">
              <el-input-number
                v-if="userStore.isLogin"
                v-model="num"
                :min="1"
                :max="stockMax"
                :disabled="goods.stock <= 0"
                controls-position="right"
              />
              <el-button
                v-if="userStore.isLogin"
                type="primary"
                :loading="adding"
                :disabled="goods.stock <= 0"
                @click="handleAddToCart"
              >
                {{ goods.stock <= 0 ? '已售罄' : '加入购物车' }}
              </el-button>
              <el-button v-else @click="goLogin">登录后购买</el-button>
            </div>

            <p v-if="!userStore.isLogin" class="detail-tip">
              游客可以浏览商品；登录买家账号后可加入购物车和留言。
            </p>
            <p v-else-if="!userStore.isBuyer" class="detail-tip">
              当前角色为{{ roleLabel(userStore.role) }}，只有买家可以加购和留言。
            </p>

            <div class="detail-promise">
              <span>产地直供</span>
              <span>品质可溯</span>
              <span>助农增收</span>
            </div>
          </div>
        </section>

        <div class="detail-body">
          <section class="detail-section">
            <h2 class="detail-section__title">商品信息</h2>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="分类">
                {{ goods.categoryName }}
              </el-descriptions-item>
              <el-descriptions-item label="产地">
                {{ goods.origin || '未填写' }}
              </el-descriptions-item>
              <el-descriptions-item label="种植/采摘时间">
                {{ goods.plantTime || '未填写' }}
              </el-descriptions-item>
              <el-descriptions-item label="库存">
                {{ goods.stock }} {{ goods.unit }}
              </el-descriptions-item>
              <el-descriptions-item label="溯源信息" :span="2">
                {{ goods.traceInfo || '暂未提供溯源信息' }}
              </el-descriptions-item>
              <el-descriptions-item label="商品简介" :span="2">
                <span class="detail-intro">{{ goods.intro || '农户暂未填写商品简介' }}</span>
              </el-descriptions-item>
            </el-descriptions>
          </section>

          <aside class="detail-farmer">
            <span class="detail-farmer__avatar">
              {{ (goods.farmerName || '农').slice(0, 1) }}
            </span>
            <h2>{{ goods.farmerName }}</h2>
            <p>从产地直接发货，减少中间环节，新鲜看得见。</p>
            <div class="detail-farmer__row">
              <span>发货地</span>
              <strong>{{ goods.origin || '—' }}</strong>
            </div>
            <div class="detail-farmer__row">
              <span>上架时间</span>
              <strong>{{ goods.createTime || '—' }}</strong>
            </div>
          </aside>
        </div>

        <section v-if="relatedLoading || relatedGoods.length" class="detail-section related-section">
          <header class="related-section__head">
            <div>
              <h2 class="detail-section__title">同类推荐</h2>
              <p class="related-section__sub">来自同一分类的其他农户商品</p>
            </div>
            <router-link
              v-if="goods.categoryId"
              :to="{ name: 'GoodsList', query: { categoryId: goods.categoryId } }"
              class="related-section__more"
            >
              查看更多 →
            </router-link>
          </header>

          <div v-loading="relatedLoading" class="related-grid">
            <router-link
              v-for="item in relatedGoods"
              :key="item.id"
              :to="{ name: 'GoodsDetail', params: { id: item.id } }"
              class="related-card"
            >
              <el-image class="related-card__image" :src="resolveImageUrl(item.imageUrl)" fit="cover" loading="lazy">
                <template #error>
                  <span class="related-card__placeholder">{{ item.goodsName?.slice(0, 1) }}</span>
                </template>
              </el-image>
              <div class="related-card__body">
                <strong>{{ item.goodsName }}</strong>
                <p>{{ item.origin || '产地直供' }} · {{ item.farmerName || '农户' }}</p>
                <span class="related-card__price">
                  ¥{{ formatMoney(item.price) }}<small>/{{ item.unit }}</small>
                </span>
              </div>
            </router-link>
          </div>
        </section>

        <section class="detail-section detail-messages">
          <header class="detail-messages__head">
            <h2 class="detail-section__title">
              商品留言
              <small>{{ messages.length }} 条</small>
            </h2>
            <span class="detail-messages__note">买家提问，农户回复后展示在这里</span>
          </header>

          <form v-if="userStore.isBuyer" class="message-form" @submit.prevent="submitMessage">
            <el-input
              v-model="messageDraft"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              resize="none"
              placeholder="想了解产地、口感、发货时间？给农户留个言吧"
            />
            <div class="message-form__actions">
              <el-button
                type="primary"
                native-type="submit"
                :loading="submitting"
                :disabled="!messageDraft.trim()"
              >
                发布留言
              </el-button>
            </div>
          </form>

          <p v-else class="detail-tip message-login-tip">
            <template v-if="!userStore.isLogin">
              登录买家账号后可以留言。
              <el-button link type="primary" @click="goLogin">去登录</el-button>
            </template>
            <template v-else>当前角色不可留言，买家登录后可提问。</template>
          </p>

          <div v-loading="messagesLoading" class="detail-message-list">
            <article v-for="message in messages" :key="message.id" class="detail-message">
              <span class="detail-message__avatar">
                {{ (message.userName || '买').slice(0, 1) }}
              </span>
              <div class="detail-message__body">
                <header class="detail-message__head">
                  <strong>{{ message.userName || '买家' }}</strong>
                  <time>{{ message.createTime }}</time>
                </header>
                <p class="detail-message__content">{{ message.content }}</p>
                <div v-if="message.replyContent" class="detail-message__reply">
                  <span class="detail-message__reply-label">农户回复</span>
                  <p>{{ message.replyContent }}</p>
                  <time v-if="message.replyTime">{{ message.replyTime }}</time>
                </div>
              </div>
            </article>

            <el-empty
              v-if="!messagesLoading && !messages.length"
              description="还没有留言，来问第一个问题吧"
              :image-size="80"
            />
          </div>
        </section>
      </template>

      <el-result
        v-else-if="notFound"
        icon="warning"
        title="商品不存在或已下架"
        sub-title="可能已经被下架，去看看其他商品吧"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/goods')">去逛其他商品</el-button>
        </template>
      </el-result>

      <el-alert
        v-else-if="loadError"
        type="warning"
        :closable="false"
        show-icon
        :title="loadError"
      >
        <el-button size="small" @click="loadGoods">重新加载</el-button>
      </el-alert>
    </div>
  </section>
</template>

<style scoped lang="scss">
.detail-crumb {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
  font-size: 12.5px;
  color: #94a3b8;
}

.detail-crumb__path {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.detail-crumb__path a {
  color: #047857;
}

.detail-crumb__current {
  max-width: 460px;
  overflow: hidden;
  color: #475569;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.detail-wrap {
  min-height: 260px;
}

.detail-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.05fr);
  gap: 24px;
  padding: 22px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 18px;
}

.detail-media {
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 14px;
  aspect-ratio: 4 / 3;
}

.detail-media__image {
  width: 100%;
  height: 100%;
}

.detail-media__placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #047857;
}

.detail-media__placeholder strong {
  font-size: 46px;
}

.detail-media__placeholder small {
  margin-top: 6px;
  font-size: 12px;
  color: #6b7280;
}

.detail-media__soldout {
  position: absolute;
  top: 14px;
  right: 14px;
  padding: 4px 12px;
  font-size: 12px;
  color: #fff;
  background-color: rgb(15 23 42 / 70%);
  border-radius: 999px;
}

.detail-gallery {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.detail-media__caption {
  position: absolute;
  left: 12px;
  bottom: 12px;
  padding: 3px 9px;
  font-size: 11px;
  color: #fff;
  background-color: rgb(15 23 42 / 58%);
  border-radius: 999px;
}

.detail-thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-thumb {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 108px;
  padding: 4px;
  font: inherit;
  color: #64748b;
  text-align: left;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 9px;
  transition: border-color 0.2s, background-color 0.2s;
}

.detail-thumb .el-image {
  width: 100%;
  height: 62px;
  overflow: hidden;
  background-color: #f1f5f9;
  border-radius: 6px;
}

.detail-thumb__label {
  padding: 0 2px;
  font-size: 11px;
}

.detail-thumb.is-active {
  color: #047857;
  background-color: #f0fdf4;
  border-color: #10b981;
}

.detail-thumb__placeholder {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  color: #047857;
  background-color: #ecfdf5;
}

.related-section {
  margin-top: 16px;
}

.related-section__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.related-section__sub {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.related-section__more {
  font-size: 12px;
  color: #059669;
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  min-height: 120px;
}

.related-card {
  overflow: hidden;
  color: inherit;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 12px;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
}

.related-card:hover {
  border-color: rgb(16 185 129 / 45%);
  box-shadow: var(--farm-card-shadow);
  transform: translateY(-2px);
}

.related-card__image {
  display: block;
  width: 100%;
  aspect-ratio: 4 / 3;
  background-color: #f1f5f9;
}

.related-card__placeholder {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  font-size: 24px;
  font-weight: 700;
  color: #047857;
  background-color: #ecfdf5;
}

.related-card__body {
  padding: 10px 11px 12px;
}

.related-card__body strong {
  display: block;
  overflow: hidden;
  font-size: 13px;
  color: #0f172a;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-card__body p {
  margin-top: 4px;
  overflow: hidden;
  font-size: 11px;
  color: #94a3b8;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-card__price {
  display: block;
  margin-top: 8px;
  font-family: var(--farm-font-mono);
  font-size: 15px;
  font-weight: 700;
  color: #dc2626;
}

.related-card__price small {
  margin-left: 2px;
  font-size: 11px;
  font-weight: 400;
  color: #94a3b8;
}

.detail-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-title {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.35;
  color: #0f172a;
}

.detail-meta {
  font-size: 12.5px;
  color: #94a3b8;
}

.detail-price {
  margin-top: 4px;
  font-family: var(--farm-font-mono);
  font-size: 34px;
  font-weight: 700;
  color: #dc2626;
}

.detail-price small {
  font-size: 13px;
  font-weight: 400;
  color: #94a3b8;
}

.detail-stock {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 10px;
  align-items: baseline;
  font-size: 13px;
  color: #475569;
}

.detail-stock small {
  font-size: 11.5px;
  color: #f59e0b;
}

.detail-stock.is-low span {
  color: #b45309;
}

.detail-buy {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  margin-top: 6px;
}

.detail-tip {
  font-size: 12px;
  color: #94a3b8;
}

.detail-promise {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 12px;
  margin-top: auto;
  border-top: 1px dashed var(--farm-border);
}

.detail-promise span {
  padding: 3px 10px;
  font-size: 11.5px;
  color: #047857;
  background-color: #f0fdf4;
  border-radius: 999px;
}

.detail-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 18px;
  margin-top: 18px;
  align-items: start;
}

.detail-section {
  padding: 18px 20px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.detail-section__title {
  margin-bottom: 14px;
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.detail-section__title small {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}

.detail-intro {
  white-space: pre-wrap;
}

.detail-farmer {
  padding: 20px;
  text-align: center;
  background: linear-gradient(180deg, #f0fdf4, #fff);
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.detail-farmer__avatar {
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  margin: 0 auto 10px;
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #34d399, #059669);
  border-radius: 50%;
}

.detail-farmer h2 {
  font-size: 17px;
  font-weight: 600;
  color: #0f172a;
}

.detail-farmer p {
  margin: 6px 0 12px;
  font-size: 12px;
  line-height: 1.7;
  color: #64748b;
}

.detail-farmer__row {
  display: flex;
  justify-content: space-between;
  padding: 7px 0;
  font-size: 12px;
  border-top: 1px dashed var(--farm-border);
}

.detail-farmer__row span {
  color: #94a3b8;
}

.detail-farmer__row strong {
  max-width: 150px;
  overflow: hidden;
  font-weight: 500;
  color: #475569;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.detail-messages {
  margin-top: 18px;
}

.detail-messages__head {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  align-items: baseline;
  justify-content: space-between;
}

.detail-messages__head .detail-section__title {
  margin-bottom: 0;
}

.detail-messages__note {
  font-size: 12px;
  color: #94a3b8;
}

.message-form {
  padding: 14px;
  margin-top: 14px;
  background-color: #f8fafc;
  border-radius: 12px;
}

.message-form__actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.message-login-tip {
  padding: 12px 14px;
  margin-top: 14px;
  background-color: #f8fafc;
  border-radius: 10px;
}

.detail-message-list {
  margin-top: 8px;
}

.detail-message {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px dashed var(--farm-border);
}

.detail-message:last-child {
  border-bottom: 0;
}

.detail-message__avatar {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 36px;
  height: 36px;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background-color: #334155;
  border-radius: 50%;
}

.detail-message__body {
  flex: 1;
  min-width: 0;
}

.detail-message__head {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
  align-items: baseline;
}

.detail-message__head strong {
  font-size: 13px;
  color: #0f172a;
}

.detail-message__head time {
  font-size: 11px;
  color: #94a3b8;
}

.detail-message__content {
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.8;
  color: #334155;
  white-space: pre-wrap;
  word-break: break-word;
}

.detail-message__reply {
  padding: 9px 12px;
  margin-top: 8px;
  background-color: #f0fdf4;
  border-radius: 8px;
}

.detail-message__reply-label {
  font-size: 11.5px;
  font-weight: 600;
  color: #047857;
}

.detail-message__reply p {
  margin-top: 2px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #365314;
  white-space: pre-wrap;
}

.detail-message__reply time {
  font-size: 10.5px;
  color: #94a3b8;
}

@media (width <= 960px) {
  .detail-main {
    grid-template-columns: 1fr;
    padding: 14px;
  }

  .detail-body {
    grid-template-columns: 1fr;
  }

  .detail-title {
    font-size: 22px;
  }

  .detail-price {
    font-size: 28px;
  }

  .detail-section {
    padding: 16px;
  }

  .related-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (width <= 640px) {
  .detail-thumb {
    width: 92px;
  }

  .detail-thumb .el-image {
    height: 52px;
  }

  .related-grid {
    grid-template-columns: 1fr;
  }
}
</style>
