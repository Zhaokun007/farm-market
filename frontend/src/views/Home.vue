<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { getCategoryList } from '@/api/category'
import { getGoodsList } from '@/api/goods'
import { addToCart } from '@/api/cart'
import { getBannerList } from '@/api/banner'
import { formatMoney, resolveImageUrl } from '@/utils'

const router = useRouter()
const userStore = useUserStore()

// ---------------- 轮播 Banner：优先使用后台配置，接口为空时用本地兜底 ----------------
const localBanners = [
  {
    id: 'fruit',
    categoryName: '果蔬',
    tag: '当季鲜果 · 产地直发',
    title: '新季苹果上市，脆甜多汁',
    desc: '从果园到餐桌，少一道中间环节，多一分新鲜。',
    cta: '逛逛果蔬'
  },
  {
    id: 'grain',
    categoryName: '粮油',
    tag: '农家粮油 · 一年一季',
    title: '自种自收的米面杂粮',
    desc: '小批量种植、现磨现发，煮饭煮粥都放心。',
    cta: '逛逛粮油'
  },
  {
    id: 'help',
    categoryName: '',
    tag: '助农增收 · 从一单开始',
    title: '每一笔订单，都直达农户',
    desc: '平台审核把关，买家买得放心，农户卖得安心。',
    cta: '去逛逛'
  }
]

const bannerSlides = ref(localBanners)
const isNarrow = useMediaQuery('(max-width: 768px)')
const bannerHeight = computed(() => (isNarrow.value ? '220px' : '360px'))

// 后端图片（尤其 /upload/...）文件丢失时的兜底：换成本地素材，避免浏览器裂图标
const FALLBACK_BANNER_IMAGE = '/images/banner/banner-01-farmland-dawn.webp'

// Banner 图片加载失败时回退到本地素材，仍失败则隐藏图片。
function handleBannerImageError(index, event) {
  const slide = bannerSlides.value[index]
  if (slide && slide.imageUrl !== FALLBACK_BANNER_IMAGE) {
    slide.imageUrl = FALLBACK_BANNER_IMAGE
    return
  }
  // 连本地兜底图都加载失败时隐藏图片，露出轮播底色
  event.target.style.visibility = 'hidden'
}

// 预加载指定轮播图，减少切换时的空白。
function preloadBannerImage(index) {
  const slide = bannerSlides.value[index]
  if (!slide?.imageUrl) return
  const image = new Image()
  image.src = resolveImageUrl(slide.imageUrl)
}

// 轮播切换时预加载当前张和下一张。
function handleBannerChange(index) {
  // 轮播切换时提前加载当前张，避免懒加载图片在切换瞬间空白
  preloadBannerImage(index)
  preloadBannerImage((index + 1) % bannerSlides.value.length)
}

// 加载后台轮播图，为空或失败时继续使用本地兜底。
async function loadBanners() {
  try {
    const data = await getBannerList({ silent: true })
    if (!Array.isArray(data) || !data.length) return
    bannerSlides.value = data.map((item) => ({
      id: `api-${item.id}`,
      title: item.title || '助农集市 · 产地好物',
      tag: '首页推荐',
      desc:
        item.description ||
        (item.linkGoodsName
          ? `推荐商品：${item.linkGoodsName}`
          : '产地直供 · 品质可溯 · 助农增收'),
      cta: item.linkGoodsId ? '查看商品' : '去逛逛',
      imageUrl: item.imageUrl,
      linkGoodsId: item.linkGoodsId || null,
      categoryName: ''
    }))

    // 只预加载第一张轮播图，其余交给浏览器懒加载
    const firstImage = bannerSlides.value.find((slide) => slide.imageUrl)?.imageUrl
    if (firstImage && !document.querySelector('link[data-banner-preload]')) {
      const link = document.createElement('link')
      link.rel = 'preload'
      link.as = 'image'
      link.href = resolveImageUrl(firstImage)
      link.dataset.bannerPreload = 'true'
      document.head.appendChild(link)
    }
  } catch (e) {
    // 接口不可用时继续使用本地兜底轮播
  }
}

// ---------------- 分类 ----------------
const categoryImageMap = {
  果蔬: '/images/category/category-fruit-veg.webp',
  粮油: '/images/category/category-grain-oil.webp',
  畜禽: '/images/category/category-livestock.webp',
  干货: '/images/category/category-dried.webp',
  水产: '/images/category/category-seafood.webp',
  茶叶: '/images/category/category-tea.webp',
  花卉: '/images/category/category-flower.webp',
  蜂蜜: '/images/category/category-honey.webp'
}

// 按分类名称取分类图，未匹配时返回空串。
function categoryImage(item) {
  return categoryImageMap[item.categoryName] || ''
}

const categories = ref([])
const categoryLoading = ref(true)
const categoryError = ref('')

// 加载分类入口数据。
async function loadCategories() {
  categoryLoading.value = true
  categoryError.value = ''
  try {
    const data = await getCategoryList({ silent: true })
    categories.value = Array.isArray(data) ? data : []
  } catch (e) {
    categoryError.value = '分类加载失败，请确认后端（8080）已启动'
  } finally {
    categoryLoading.value = false
  }
}

// ---------------- 商品列表（搜索 + 分类筛选联动） ----------------
const goods = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 8
const keyword = ref('')
const activeCategoryId = ref(null)
const goodsLoading = ref(true)
const goodsError = ref('')
const goodsSection = ref(null)
let goodsRequestId = 0

const hasFilters = computed(
  () => Boolean(keyword.value.trim()) || activeCategoryId.value !== null
)

const activeCategoryName = computed(
  () =>
    categories.value.find((item) => item.id === activeCategoryId.value)?.categoryName ||
    ''
)

const goodsTitle = computed(() => {
  const kw = keyword.value.trim()
  if (kw && activeCategoryName.value) return `${activeCategoryName.value} · 搜索“${kw}”`
  if (kw) return `搜索“${kw}”`
  if (activeCategoryId.value !== null) {
    return activeCategoryName.value ? `${activeCategoryName.value} · 在售商品` : '分类商品'
  }
  return '热门商品'
})

const goodsSubtitle = computed(() => {
  if (hasFilters.value) return `共找到 ${total.value} 件商品`
  return '按销量排序，看看大家最近都在买什么'
})

const goodsEmptyText = computed(() =>
  hasFilters.value
    ? '没有找到匹配的商品，换个关键词或分类试试'
    : '暂无在售商品，农户上架并通过审核后会出现在这里'
)

// 按分类或关键字分页加载热门商品，并丢弃过期请求结果。
async function loadGoods() {
  const requestId = ++goodsRequestId
  goodsLoading.value = true
  goodsError.value = ''
  try {
    const page = await getGoodsList(
      {
        pageNum: pageNum.value,
        pageSize,
        categoryId: activeCategoryId.value ?? undefined,
        keyword: keyword.value.trim() || undefined,
        sortBy: 'sales'
      },
      { silent: true }
    )
    if (requestId !== goodsRequestId) return
    goods.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    if (requestId !== goodsRequestId) return
    goodsError.value = '商品加载失败，请确认后端（8080）已启动'
  } finally {
    if (requestId === goodsRequestId) goodsLoading.value = false
  }
}

// 平滑滚动到商品区。
function scrollToGoods() {
  goodsSection.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

// 按索引循环生成分类卡片配色。
function categoryTone(index) {
  return `tone-${index % 4}`
}

// 选择分类并刷新商品区。
function selectCategory(categoryId) {
  activeCategoryId.value = categoryId
  pageNum.value = 1
  loadGoods()
  scrollToGoods()
}

// 搜索商品并滚动到商品区。
function handleSearch() {
  pageNum.value = 1
  loadGoods()
  scrollToGoods()
}

// 清空搜索和分类筛选。
function clearFilters() {
  keyword.value = ''
  activeCategoryId.value = null
  pageNum.value = 1
  loadGoods()
}

// 切换页码并刷新商品区。
function handlePageChange(page) {
  pageNum.value = page
  loadGoods()
  scrollToGoods()
}

// 处理 Banner 点击：跳商品详情或按分类筛选商品。
function applyBanner(slide) {
  if (slide.linkGoodsId) {
    router.push({ name: 'GoodsDetail', params: { id: slide.linkGoodsId } })
    return
  }
  const target = slide.categoryName
    ? categories.value.find((item) => item.categoryName === slide.categoryName)
    : null
  activeCategoryId.value = target ? target.id : null
  keyword.value = ''
  pageNum.value = 1
  loadGoods()
  scrollToGoods()
}

// 跳转商品详情页。
function openGoods(item) {
  router.push({ name: 'GoodsDetail', params: { id: item.id } })
}

// 带着当前筛选条件跳转全部商品页。
function goGoodsList() {
  const query = {}
  if (activeCategoryId.value) query.categoryId = activeCategoryId.value
  if (keyword.value.trim()) query.keyword = keyword.value.trim()
  router.push({ name: 'GoodsList', query })
}

const addingId = ref(null)

// 校验买家身份后快速加购 1 件。
async function quickAdd(item) {
  if (!userStore.isBuyer) {
    ElMessage.warning('请先登录买家账号')
    return
  }
  addingId.value = item.id
  try {
    await addToCart({ goodsId: item.id, num: 1 })
    ElMessage.success('已加入购物车')
  } catch (e) {
    // 错误提示由 request.js 统一处理（未登录/下架/库存不足等）
  } finally {
    addingId.value = null
  }
}

// 首次挂载时加载轮播、分类和商品。
onMounted(() => {
  loadBanners()
  loadCategories()
  loadGoods()
})

// ---------------- 农户 / 助农介绍 ----------------
const farmerSteps = [
  { title: '农户上架', desc: '拍照、填产地与价格，提交审核' },
  { title: '平台把关', desc: '管理员审核信息，通过后才展示' },
  { title: '下单助农', desc: '买家下单付款，订单直达农户' }
]

const farmerPoints = [
  '农户自产直供，没有中间商赚差价',
  '审核通过才上架，产地、库存、图片要真实',
  '销量与收入实时统计，经营有数据可依'
]

const farmerCtaLabel = computed(() => {
  if (!userStore.isLogin) return '我是农户，去注册'
  if (userStore.isFarmer) return '进入个人中心'
  return '先逛逛商品'
})

// 处理农户入驻按钮：注册、进个人中心或浏览商品。
function handleFarmerCta() {
  if (!userStore.isLogin) {
    router.push({ name: 'Login', query: { tab: 'register' } })
    return
  }
  if (userStore.isFarmer) {
    router.push({ name: 'Profile' })
    return
  }
  scrollToGoods()
}

// ---------------- 首页入口文案 ----------------
const workspaceText = computed(() => {
  if (userStore.isAdmin) return '管理后台'
  if (userStore.isFarmer) return '农户工作台'
  return '不可用'
})

const actions = computed(() => {
  if (!userStore.isLogin) {
    return [
      { label: '登录体验', type: 'primary', to: { name: 'Login' } },
      { label: '注册账号', type: 'default', to: { name: 'Login', query: { tab: 'register' } } }
    ]
  }
  if (userStore.isAdmin) {
    return [
      { label: '进入管理后台', type: 'primary', to: { name: 'AdminUser' } },
      { label: '个人中心', type: 'default', to: { name: 'Profile' } }
    ]
  }
  if (userStore.isFarmer) {
    return [
      { label: '农户工作台', type: 'primary', to: { name: 'FarmerGoods' } },
      { label: '个人中心', type: 'default', to: { name: 'Profile' } }
    ]
  }
  return [
    { label: '去购物车', type: 'primary', to: { name: 'Cart' } },
    { label: '我的订单', type: 'default', to: { name: 'Order' } }
  ]
})
</script>

<template>
  <div class="home">
    <!-- 顶部主张 -->
    <section class="hero">
      <div class="app-container hero__inner">
        <div class="hero__content">
          <p class="hero__eyebrow">农村农产品线上展销平台</p>
          <h1 class="hero__title">
            把田间地头的鲜货<br />
            送到千家万户的餐桌
          </h1>
          <p class="hero__desc">
            农户直接发布、管理员审核把关、买家线上下单。<br />
            产地直供，价格透明，让好农产品卖出好价钱。
          </p>
          <div class="hero__actions">
            <el-button
              v-for="action in actions"
              :key="action.label"
              :type="action.type"
              size="large"
              round
              @click="router.push(action.to)"
            >
              {{ action.label }}
            </el-button>
          </div>
        </div>

        <aside class="status-card">
          <p class="status-card__title">当前登录状态</p>

          <template v-if="userStore.isLogin">
            <div class="status-card__row">
              <span>账号</span>
              <strong>{{ userStore.displayName }}</strong>
            </div>
            <div class="status-card__row">
              <span>角色</span>
              <strong>{{ userStore.roleText }}</strong>
            </div>
            <div class="status-card__row">
              <span>工作台入口</span>
              <strong>{{ workspaceText }}</strong>
            </div>
          </template>
          <p v-else class="status-card__guest">
            未登录 · 游客可浏览商品，购物车和订单需要先登录
          </p>

          <p class="status-card__note">
            三端页面已接入真实接口：买家购物车/订单/售后、农户工作台、后台管理、AI 导购。
          </p>
        </aside>
      </div>
    </section>

    <!-- 轮播 Banner -->
    <section class="app-container banner-wrap">
      <el-carousel class="banner" :height="bannerHeight" :interval="5000" arrow="hover" @change="handleBannerChange">
        <el-carousel-item v-for="(slide, index) in bannerSlides" :key="slide.id">
          <div
            class="banner-slide"
            :class="[`banner-slide--${slide.id}`, { 'has-image': Boolean(slide.imageUrl) }]"
          >
            <img
              v-if="slide.imageUrl"
              class="banner-slide__bg"
              :src="resolveImageUrl(slide.imageUrl)"
              :loading="index === 0 ? 'eager' : 'lazy'"
              :fetchpriority="index === 0 ? 'high' : 'auto'"
              alt=""
              @error="handleBannerImageError(index, $event)"
            />
            <div class="banner-slide__copy">
              <span class="banner-slide__tag">{{ slide.tag }}</span>
              <h2 class="banner-slide__title">{{ slide.title }}</h2>
              <p class="banner-slide__desc">{{ slide.desc }}</p>
              <el-button round class="banner-slide__cta" @click="applyBanner(slide)">
                {{ slide.cta }}
              </el-button>
            </div>
            <span class="banner-slide__blob banner-slide__blob--a" aria-hidden="true"></span>
            <span class="banner-slide__blob banner-slide__blob--b" aria-hidden="true"></span>
          </div>
        </el-carousel-item>
      </el-carousel>
    </section>

    <!-- 分类 -->
    <section class="app-container block">
      <header class="block__head">
        <div>
          <h2 class="block__title">按分类逛</h2>
          <p class="block__subtitle">果蔬粮油、畜禽水产、茶叶花卉蜂蜜，点分类直接筛选下方商品</p>
        </div>
        <span v-if="!categoryLoading && !categoryError && categories.length" class="block__count">
          {{ categories.length }} 个分类
        </span>
      </header>

      <div v-if="categoryLoading" class="category-grid">
        <el-skeleton v-for="i in 4" :key="i" animated>
          <template #template>
            <el-skeleton-item variant="rect" style="height: 78px; border-radius: 14px" />
          </template>
        </el-skeleton>
      </div>

      <el-empty v-else-if="categoryError" :image-size="72" :description="categoryError">
        <el-button type="primary" plain @click="loadCategories">重新加载</el-button>
      </el-empty>

      <el-empty v-else-if="!categories.length" :image-size="72" description="暂无分类" />

      <div v-else class="category-grid">
        <button
          v-for="(item, index) in categories"
          :key="item.id"
          type="button"
          class="category-card"
          :class="categoryTone(index)"
          @click="selectCategory(item.id)"
        >
          <span class="category-card__badge">
            <img
              v-if="categoryImage(item)"
              class="category-card__thumb"
              :src="categoryImage(item)"
              :alt="item.categoryName"
              loading="lazy"
            />
            <template v-else>{{ item.categoryName.slice(0, 1) }}</template>
          </span>
          <span class="category-card__meta">
            <strong>{{ item.categoryName }}</strong>
            <small>点击筛选商品</small>
          </span>
          <span class="category-card__arrow">→</span>
        </button>
      </div>
    </section>

    <!-- 商品列表：搜索 + 分类筛选 -->
    <section ref="goodsSection" class="app-container block goods-section">
      <header class="block__head">
        <div>
          <h2 class="block__title">{{ goodsTitle }}</h2>
          <p class="block__subtitle">{{ goodsSubtitle }}</p>
        </div>
        <div class="block__aside">
          <span v-if="!goodsLoading && !goodsError" class="block__count">共 {{ total }} 件</span>
          <el-button text type="primary" @click="goGoodsList">查看全部商品 →</el-button>
        </div>
      </header>

      <div class="goods-toolbar">
        <div class="goods-toolbar__search">
          <el-input
            v-model="keyword"
            placeholder="搜索商品名称，如：苹果"
            clearable
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
          <el-button type="primary" @click="handleSearch">搜索</el-button>
        </div>

        <div class="goods-toolbar__chips">
          <button
            type="button"
            class="chip"
            :class="{ 'is-active': activeCategoryId === null }"
            @click="selectCategory(null)"
          >
            全部
          </button>
          <button
            v-for="item in categories"
            :key="item.id"
            type="button"
            class="chip"
            :class="{ 'is-active': activeCategoryId === item.id }"
            @click="selectCategory(item.id)"
          >
            {{ item.categoryName }}
          </button>
        </div>
      </div>

      <div v-if="goodsLoading" class="goods-grid">
        <div v-for="i in 4" :key="i" class="goods-skeleton">
          <el-skeleton animated>
            <template #template>
              <el-skeleton-item variant="image" style="width: 100%; height: 170px" />
              <div style="padding: 14px">
                <el-skeleton-item variant="h3" style="width: 70%" />
                <el-skeleton-item variant="text" style="width: 45%; margin-top: 10px" />
              </div>
            </template>
          </el-skeleton>
        </div>
      </div>

      <el-empty v-else-if="goodsError" :image-size="72" :description="goodsError">
        <el-button type="primary" plain @click="loadGoods">重新加载</el-button>
      </el-empty>

      <el-empty v-else-if="!goods.length" :image-size="72" :description="goodsEmptyText">
        <el-button v-if="hasFilters" type="primary" plain @click="clearFilters">
          清空筛选
        </el-button>
      </el-empty>

      <template v-else>
        <div class="goods-grid">
          <article
            v-for="(item, index) in goods"
            :key="item.id"
            class="goods-card"
            role="button"
            tabindex="0"
            @click="openGoods(item)"
            @keyup.enter="openGoods(item)"
          >
            <span class="goods-card__media">
              <el-image
                class="goods-card__image"
                :src="resolveImageUrl(item.imageUrl)"
                :alt="item.goodsName"
                fit="cover"
                loading="lazy"
              >
                <template #error>
                  <span class="goods-card__placeholder">
                    <strong>{{ item.goodsName.slice(0, 1) }}</strong>
                    <small>暂无图片</small>
                  </span>
                </template>
              </el-image>
              <span
                v-if="!hasFilters && index < 3"
                class="goods-card__rank"
                :class="`goods-card__rank--${index + 1}`"
              >
                TOP{{ index + 1 }}
              </span>
            </span>

            <span class="goods-card__body">
              <strong class="goods-card__name">{{ item.goodsName }}</strong>
              <small class="goods-card__meta">
                {{ item.origin || '产地直供' }} · {{ item.farmerName }}
              </small>
              <span class="goods-card__foot">
                <span class="goods-card__price">
                  ¥{{ formatMoney(item.price) }}<small>/{{ item.unit }}</small>
                </span>
                <span class="goods-card__sales">已售 {{ item.sales ?? 0 }}</span>
              </span>
              <span v-if="userStore.isBuyer" class="goods-card__cart">
                <el-button
                  size="small"
                  type="primary"
                  plain
                  :loading="addingId === item.id"
                  @click.stop="quickAdd(item)"
                >
                  加入购物车
                </el-button>
              </span>
            </span>
          </article>
        </div>

        <div v-if="total > pageSize" class="goods-pagination">
          <el-pagination
            :current-page="pageNum"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            size="small"
            background
            @current-change="handlePageChange"
          />
        </div>
      </template>
    </section>

    <!-- 农户 / 助农 -->
    <section class="app-container block">
      <div class="farmer-panel">
        <div class="farmer-panel__copy">
          <span class="farmer-panel__eyebrow">助农 · 从一单开始</span>
          <h2 class="farmer-panel__title">让好农产品，被更多人看见</h2>
          <p class="farmer-panel__desc">
            农家自产、平台把关、线上下单。省去中间环节，买家买到新鲜与实惠，
            农户也能把地里的收成卖到更远的地方。
          </p>
          <ul class="farmer-points">
            <li v-for="point in farmerPoints" :key="point">{{ point }}</li>
          </ul>
          <div class="farmer-panel__actions">
            <el-button type="primary" round @click="handleFarmerCta">
              {{ farmerCtaLabel }}
            </el-button>
            <el-button text class="farmer-panel__link" @click="scrollToGoods">
              先去逛逛商品 →
            </el-button>
          </div>
        </div>

        <ol class="farmer-steps">
          <li v-for="(step, index) in farmerSteps" :key="step.title" class="farmer-step">
            <span class="farmer-step__no">{{ String(index + 1).padStart(2, '0') }}</span>
            <div>
              <strong>{{ step.title }}</strong>
              <p>{{ step.desc }}</p>
            </div>
          </li>
        </ol>
      </div>
    </section>

  </div>
</template>

<style scoped lang="scss">
.hero {
  padding: 56px 0 48px;
  background:
    radial-gradient(circle at 88% 18%, rgb(16 185 129 / 16%), transparent 42%),
    linear-gradient(160deg, #ecfdf5 0%, #f5f7f6 70%);
  border-bottom: 1px solid var(--farm-border);
}

.hero__inner {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(280px, 0.6fr);
  gap: 36px;
  align-items: center;
}

.hero__eyebrow {
  display: inline-block;
  padding: 4px 12px;
  font-size: 12px;
  color: #047857;
  letter-spacing: 1px;
  background-color: rgb(16 185 129 / 12%);
  border-radius: 999px;
}

.hero__title {
  margin: 16px 0;
  font-size: clamp(28px, 4vw, 42px);
  font-weight: 700;
  line-height: 1.3;
  color: #064e3b;
}

.hero__desc {
  font-size: 15px;
  line-height: 1.9;
  color: var(--farm-text-secondary);
}

.hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 26px;
}

.status-card {
  padding: 22px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
  box-shadow: var(--farm-card-shadow);
}

.status-card__title {
  margin-bottom: 14px;
  font-size: 14px;
  font-weight: 600;
  color: #047857;
}

.status-card__row {
  display: flex;
  justify-content: space-between;
  padding: 7px 0;
  font-size: 13px;
  color: var(--farm-text-secondary);
  border-bottom: 1px dashed var(--farm-border);
}

.status-card__row strong {
  color: var(--farm-text);
}

.status-card__guest {
  font-size: 13px;
  color: var(--farm-text-secondary);
}

.status-card__note {
  margin-top: 12px;
  font-size: 12px;
  line-height: 1.7;
  color: #94a3b8;
}

// ---------------- 轮播 Banner ----------------
.banner-wrap {
  padding-top: 28px;
}

.banner {
  overflow: hidden;
  border-radius: 18px;
  box-shadow: 0 12px 30px rgb(6 95 70 / 14%);
}

.banner-slide {
  position: relative;
  display: flex;
  align-items: center;
  height: 100%;
  padding: 0 56px;
  overflow: hidden;
  color: #fff;
}

.banner-slide__bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.banner-slide.has-image::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  content: '';
  background: linear-gradient(90deg, rgb(6 78 59 / 74%), rgb(6 78 59 / 18%));
}

.banner-slide--fruit {
  background: linear-gradient(115deg, #065f46 0%, #059669 52%, #34d399 100%);
}

.banner-slide--grain {
  background: linear-gradient(115deg, #064e3b 0%, #0f766e 55%, #2dd4bf 100%);
}

.banner-slide--help {
  background: linear-gradient(115deg, #0f766e 0%, #10b981 55%, #6ee7b7 100%);
}

.banner-slide__copy {
  position: relative;
  z-index: 2;
  max-width: 620px;
}

.banner-slide__tag {
  display: inline-block;
  padding: 4px 12px;
  font-size: 12px;
  letter-spacing: 1px;
  background-color: rgb(255 255 255 / 18%);
  border: 1px solid rgb(255 255 255 / 28%);
  border-radius: 999px;
}

.banner-slide__title {
  margin: 14px 0 8px;
  font-size: clamp(20px, 2.4vw, 28px);
  font-weight: 700;
  letter-spacing: 0.5px;
}

.banner-slide__desc {
  font-size: 13px;
  line-height: 1.8;
  color: rgb(255 255 255 / 86%);
}

.banner-slide__cta.el-button {
  margin-top: 18px;
  font-weight: 600;
  color: #047857;
  background-color: #fff;
  border-color: #fff;
}

.banner-slide__blob {
  position: absolute;
  z-index: 1;
  background-color: rgb(255 255 255 / 12%);
  border-radius: 50%;
}

.banner-slide__blob--a {
  top: -90px;
  right: 40px;
  width: 240px;
  height: 240px;
}

.banner-slide__blob--b {
  right: -60px;
  bottom: -120px;
  width: 320px;
  height: 320px;
  background-color: rgb(255 255 255 / 8%);
}

.banner :deep(.el-carousel__arrow) {
  background-color: rgb(0 0 0 / 22%);
}

.banner :deep(.el-carousel__indicators--horizontal) {
  left: 56px;
  transform: none;
}

.banner :deep(.el-carousel__button) {
  width: 22px;
  height: 4px;
  border-radius: 999px;
}

// ---------------- 区块通用 ----------------
.block {
  padding-top: 42px;
}

.block__head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
}

.block__title {
  font-size: 22px;
  font-weight: 700;
  color: #064e3b;
}

.block__subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: var(--farm-text-secondary);
}

.block__count {
  padding: 4px 12px;
  font-size: 12px;
  color: #047857;
  background-color: rgb(16 185 129 / 10%);
  border-radius: 999px;
}

.block__aside {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

// ---------------- 分类 ----------------
.category-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.category-card {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 16px;
  font: inherit;
  text-align: left;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 14px;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
}

.category-card:hover {
  border-color: rgb(16 185 129 / 45%);
  box-shadow: var(--farm-card-shadow);
  transform: translateY(-2px);
}

.category-card__badge {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 42px;
  height: 42px;
  overflow: hidden;
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  border-radius: 12px;
}

.category-card__thumb {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.tone-0 .category-card__badge {
  background: linear-gradient(135deg, #34d399, #10b981);
}

.tone-1 .category-card__badge {
  background: linear-gradient(135deg, #6ee7b7, #059669);
}

.tone-2 .category-card__badge {
  background: linear-gradient(135deg, #5eead4, #0d9488);
}

.tone-3 .category-card__badge {
  background: linear-gradient(135deg, #a7f3d0, #10b981);
}

.category-card__meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.category-card__meta strong {
  font-size: 15px;
  color: var(--farm-text);
}

.category-card__meta small {
  font-size: 12px;
  color: #94a3b8;
}

.category-card__arrow {
  margin-left: auto;
  font-size: 16px;
  color: #cbd5e1;
  transition: color 0.2s, transform 0.2s;
}

.category-card:hover .category-card__arrow {
  color: #10b981;
  transform: translateX(2px);
}

// ---------------- 商品搜索 / 筛选 ----------------
.goods-section {
  scroll-margin-top: calc(var(--farm-header-height) + 16px);
}

.goods-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  margin-bottom: 18px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 14px;
}

.goods-toolbar__search {
  display: flex;
  gap: 8px;
  width: 360px;
  max-width: 100%;
}

.goods-toolbar__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  padding: 6px 15px;
  font: inherit;
  font-size: 13px;
  color: #475569;
  white-space: nowrap;
  cursor: pointer;
  background-color: #f8fafc;
  border: 1px solid var(--farm-border);
  border-radius: 999px;
  transition: all 0.18s;
}

.chip:hover {
  color: #047857;
  border-color: rgb(16 185 129 / 55%);
}

.chip.is-active {
  font-weight: 600;
  color: #fff;
  background-color: #10b981;
  border-color: #10b981;
}

// ---------------- 商品卡片 ----------------
.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.goods-card {
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
  font: inherit;
  text-align: left;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
  transition: transform 0.2s, box-shadow 0.2s;
}

.goods-card:hover {
  box-shadow: 0 12px 28px rgb(15 118 110 / 14%);
  transform: translateY(-3px);
}

.goods-card__media {
  position: relative;
  display: block;
  height: 172px;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
}

.goods-card__image {
  display: block;
  width: 100%;
  height: 172px;
}

.goods-card__placeholder {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 172px;
  color: #047857;
  background: linear-gradient(135deg, #d1fae5, #a7f3d0);
}

.goods-card__placeholder strong {
  font-size: 40px;
  font-weight: 700;
  opacity: 0.85;
}

.goods-card__placeholder small {
  font-size: 12px;
  opacity: 0.75;
}

.goods-card__rank {
  position: absolute;
  top: 10px;
  left: 10px;
  padding: 2px 10px;
  font-size: 11px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.5px;
  border-radius: 999px;
  box-shadow: 0 2px 6px rgb(0 0 0 / 18%);
}

.goods-card__rank--1 {
  background: linear-gradient(135deg, #fbbf24, #f59e0b);
}

.goods-card__rank--2 {
  background: linear-gradient(135deg, #cbd5e1, #94a3b8);
}

.goods-card__rank--3 {
  background: linear-gradient(135deg, #d8a15f, #b45309);
}

.goods-card__body {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px;
}

.goods-card__name {
  overflow: hidden;
  font-size: 15px;
  color: var(--farm-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-card__meta {
  overflow: hidden;
  font-size: 12px;
  color: #94a3b8;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-card__foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 4px;
}

.goods-card__cart {
  margin-top: 4px;
}

.goods-card__cart .el-button {
  width: 100%;
}

.goods-card:focus-visible {
  outline: 2px solid #10b981;
  outline-offset: 2px;
}

.goods-card__price {
  font-size: 18px;
  font-weight: 700;
  color: #dc2626;
}

.goods-card__price small {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}

.goods-card__sales {
  font-size: 12px;
  color: #94a3b8;
}

.goods-skeleton {
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.goods-pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

// ---------------- 助农介绍 ----------------
.farmer-panel {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
  gap: 30px;
  padding: 30px;
  background: linear-gradient(135deg, #ecfdf5 0%, #f0fdf4 55%, #dcfce7 100%);
  border: 1px solid #bbf7d0;
  border-radius: 20px;
}

.farmer-panel__eyebrow {
  display: inline-block;
  padding: 3px 12px;
  font-size: 12px;
  color: #047857;
  letter-spacing: 1px;
  background-color: rgb(16 185 129 / 12%);
  border-radius: 999px;
}

.farmer-panel__title {
  margin: 14px 0 10px;
  font-size: 24px;
  font-weight: 700;
  color: #064e3b;
}

.farmer-panel__desc {
  font-size: 14px;
  line-height: 1.9;
  color: #365314;
}

.farmer-points {
  padding: 0;
  margin: 16px 0 0;
  list-style: none;
}

.farmer-points li {
  position: relative;
  padding-left: 20px;
  font-size: 13px;
  line-height: 2;
  color: #3f6212;
}

.farmer-points li::before {
  position: absolute;
  top: 9px;
  left: 0;
  width: 8px;
  height: 8px;
  content: '';
  background-color: #10b981;
  border-radius: 50%;
}

.farmer-panel__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  margin-top: 22px;
}

.farmer-panel__link.el-button {
  color: #047857;
}

.farmer-steps {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0;
  margin: 0;
  list-style: none;
}

.farmer-step {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  padding: 16px;
  background-color: #fff;
  border: 1px solid #d1fae5;
  border-radius: 14px;
}

.farmer-step__no {
  flex-shrink: 0;
  width: 38px;
  font-size: 20px;
  font-weight: 700;
  color: #10b981;
  letter-spacing: 1px;
}

.farmer-step strong {
  display: block;
  font-size: 15px;
  color: var(--farm-text);
}

.farmer-step p {
  margin-top: 2px;
  font-size: 12.5px;
  color: #64748b;
}

@media (width <= 1100px) {
  .category-grid,
  .goods-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (width <= 900px) {
  .hero__inner {
    grid-template-columns: 1fr;
  }

  .hero {
    padding: 36px 0;
  }

  .category-grid,
  .goods-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .farmer-panel {
    grid-template-columns: 1fr;
    gap: 20px;
    padding: 24px;
  }

  .banner-slide {
    padding: 0 32px;
  }

  .banner :deep(.el-carousel__indicators--horizontal) {
    left: 32px;
  }
}

@media (width <= 640px) {
  .goods-grid {
    grid-template-columns: 1fr;
  }

  .category-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .category-card {
    padding: 12px;
  }

  .category-card__badge {
    width: 36px;
    height: 36px;
    font-size: 16px;
  }

  .block {
    padding-top: 30px;
  }

  .block__title {
    font-size: 20px;
  }

  .goods-toolbar {
    flex-direction: column;
    align-items: stretch;
    width: 100%;
    min-width: 0;
  }

  .goods-toolbar__search {
    width: 100%;
    min-width: 0;
  }

  .goods-toolbar__search :deep(.el-input) {
    min-width: 0;
  }

  .goods-toolbar__chips {
    width: 100%;
    min-width: 0;
    max-width: 100%;
    overflow-x: auto;
    flex-wrap: nowrap;
    padding-bottom: 4px;
  }

  .goods-toolbar__chips .chip {
    flex: 0 0 auto;
  }

  .banner-slide {
    padding: 0 22px;
  }

  .banner-slide__title {
    margin: 10px 0 6px;
    font-size: 18px;
  }

  .banner-slide__desc {
    font-size: 12px;
  }

  .banner :deep(.el-carousel__indicators--horizontal) {
    left: 22px;
  }

  .farmer-panel__title {
    font-size: 20px;
  }
}
</style>
