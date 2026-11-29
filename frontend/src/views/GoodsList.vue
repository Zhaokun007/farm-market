<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCategoryList } from '@/api/category'
import { getGoodsList } from '@/api/goods'
import { addToCart } from '@/api/cart'
import { useUserStore } from '@/store/user'
import { formatMoney, resolveImageUrl } from '@/utils'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const categories = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const loadError = ref('')
const addingId = ref(null)

const sortOptions = [
  { value: 'latest', label: '综合' },
  { value: 'sales', label: '销量' },
  { value: 'priceAsc', label: '价格↑' },
  { value: 'priceDesc', label: '价格↓' }
]

const query = reactive({
  pageNum: 1,
  pageSize: 12,
  keyword: '',
  categoryId: '',
  sortBy: 'latest'
})

const hasFilters = computed(
  () => Boolean(query.keyword.trim() || query.categoryId !== '' || query.sortBy !== 'latest')
)

// 从路由参数初始化分类、关键字和排序。
function initFromRoute() {
  const categoryId = Number(route.query.categoryId)
  if (categoryId) query.categoryId = categoryId
  query.keyword = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  if (sortOptions.some((item) => item.value === route.query.sortBy)) {
    query.sortBy = route.query.sortBy
  }
}

// 把当前筛选条件同步到路由 query。
function syncQuery() {
  const next = {}
  if (query.categoryId !== '') next.categoryId = query.categoryId
  if (query.keyword.trim()) next.keyword = query.keyword.trim()
  if (query.sortBy !== 'latest') next.sortBy = query.sortBy
  router.replace({ name: 'GoodsList', query: next })
}

// 加载分类筛选选项。
async function loadCategories() {
  try {
    const data = await getCategoryList({ silent: true })
    categories.value = Array.isArray(data) ? data : []
  } catch (e) {
    categories.value = []
  }
}

// 按当前筛选条件分页加载商品。
async function loadGoods() {
  loading.value = true
  loadError.value = ''
  try {
    const page = await getGoodsList(
      {
        pageNum: query.pageNum,
        pageSize: query.pageSize,
        categoryId: query.categoryId === '' ? undefined : query.categoryId,
        keyword: query.keyword.trim() || undefined,
        sortBy: query.sortBy
      },
      { silent: true }
    )
    list.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    loadError.value = '商品加载失败，请检查后端（8080）是否已启动'
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时初始化筛选并加载分类和商品。
onMounted(() => {
  initFromRoute()
  loadCategories()
  loadGoods()
})

// 搜索时回到第一页、同步路由并重新加载。
function handleSearch() {
  query.pageNum = 1
  syncQuery()
  loadGoods()
}

// 切换排序时回到第一页并重新加载。
function handleSort() {
  query.pageNum = 1
  syncQuery()
  loadGoods()
}

// 选择分类筛选并重新加载。
function selectCategory(id) {
  query.categoryId = id
  query.pageNum = 1
  syncQuery()
  loadGoods()
}

// 清空筛选条件并回到默认列表。
function resetFilters() {
  query.keyword = ''
  query.categoryId = ''
  query.sortBy = 'latest'
  query.pageNum = 1
  router.replace({ name: 'GoodsList' })
  loadGoods()
}

// 切换每页条数时回到第一页。
function handleSizeChange() {
  query.pageNum = 1
  loadGoods()
}

// 跳转商品详情页。
function openGoods(item) {
  router.push({ name: 'GoodsDetail', params: { id: item.id } })
}

// 跳转登录页并带上当前页面地址。
function goLogin() {
  router.push({ name: 'Login', query: { redirect: route.fullPath } })
}

// 校验登录和买家身份后快速加购 1 件。
async function quickAdd(item) {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录买家账号')
    goLogin()
    return
  }
  if (!userStore.isBuyer) {
    ElMessage.info('只有买家账号可以加入购物车')
    return
  }

  addingId.value = item.id
  try {
    await addToCart({ goodsId: item.id, num: 1 })
    ElMessage.success(`已将「${item.goodsName}」加入购物车`)
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    addingId.value = null
  }
}
</script>

<template>
  <section class="app-container page goods-list-page">
    <header class="goods-list-head">
      <div>
        <h1 class="page-title">全部商品</h1>
        <p class="page-desc">
          产地直供的果蔬、粮油、畜禽、干货、水产、茶叶、花卉与蜂蜜，支持按分类、价格和销量筛选。
        </p>
      </div>
      <el-tag type="success" effect="plain" round>共 {{ total }} 件</el-tag>
    </header>

    <section class="goods-filter">
      <div class="goods-filter__row">
        <el-input
          v-model="query.keyword"
          placeholder="搜索商品名称，如：苹果"
          clearable
          class="goods-filter__search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        >
          <template #append>
            <el-button @click="handleSearch">搜索</el-button>
          </template>
        </el-input>

        <el-radio-group v-model="query.sortBy" size="small" @change="handleSort">
          <el-radio-button
            v-for="item in sortOptions"
            :key="item.value"
            :value="item.value"
          >
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
      </div>

      <div class="goods-filter__chips">
        <button
          type="button"
          class="chip"
          :class="{ 'is-active': query.categoryId === '' }"
          @click="selectCategory('')"
        >
          全部
        </button>
        <button
          v-for="item in categories"
          :key="item.id"
          type="button"
          class="chip"
          :class="{ 'is-active': query.categoryId === item.id }"
          @click="selectCategory(item.id)"
        >
          {{ item.categoryName }}
        </button>
      </div>
    </section>

    <el-alert
      v-if="loadError"
      class="goods-list-error"
      type="warning"
      :closable="false"
      show-icon
      :title="loadError"
    >
      <el-button size="small" @click="loadGoods">重新加载</el-button>
    </el-alert>

    <div v-loading="loading" class="goods-grid-wrap">
      <div v-if="list.length" class="goods-grid">
        <article
          v-for="item in list"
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
            <span v-if="item.stock <= 0" class="goods-card__soldout">已售罄</span>
          </span>

          <span class="goods-card__body">
            <strong class="goods-card__name">{{ item.goodsName }}</strong>
            <small class="goods-card__meta">
              {{ item.categoryName }} · {{ item.origin || '产地直供' }} · {{ item.farmerName }}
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
                :disabled="item.stock <= 0"
                :loading="addingId === item.id"
                @click.stop="quickAdd(item)"
              >
                {{ item.stock <= 0 ? '库存不足' : '加入购物车' }}
              </el-button>
            </span>
          </span>
        </article>
      </div>

      <el-empty
        v-else-if="!loading"
        :description="hasFilters ? '没有找到符合条件的商品' : '暂时还没有上架商品'"
      >
        <el-button v-if="hasFilters" type="primary" plain @click="resetFilters">
          清空筛选
        </el-button>
        <el-button v-else @click="router.push('/')">回首页看看</el-button>
      </el-empty>
    </div>

    <div v-if="total > query.pageSize" class="goods-list-pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[12, 24, 36]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="loadGoods"
        @size-change="handleSizeChange"
      />
    </div>
  </section>
</template>

<style scoped lang="scss">
.goods-list-head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}

.goods-filter {
  padding: 16px 18px;
  margin-bottom: 16px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 14px;
}

.goods-filter__row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
}

.goods-filter__search {
  max-width: 420px;
}

.goods-filter__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.chip {
  padding: 6px 14px;
  font: inherit;
  font-size: 12.5px;
  color: #475569;
  cursor: pointer;
  background-color: #f8fafc;
  border: 1px solid var(--farm-border);
  border-radius: 999px;
  transition: all 0.18s;
}

.chip:hover {
  color: #047857;
  border-color: #6ee7b7;
}

.chip.is-active {
  font-weight: 600;
  color: #047857;
  background-color: rgb(16 185 129 / 12%);
  border-color: #10b981;
}

.goods-list-error {
  margin-bottom: 16px;
}

.goods-grid-wrap {
  min-height: 220px;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.goods-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 14px;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
}

.goods-card:hover {
  border-color: rgb(16 185 129 / 35%);
  box-shadow: 0 14px 30px rgb(15 23 42 / 8%);
  transform: translateY(-3px);
}

.goods-card__media {
  position: relative;
  display: block;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
}

.goods-card__image {
  width: 100%;
  height: 100%;
}

.goods-card__placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #047857;
}

.goods-card__placeholder strong {
  font-size: 26px;
}

.goods-card__placeholder small {
  margin-top: 4px;
  font-size: 11px;
  color: #6b7280;
}

.goods-card__soldout {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 2px 8px;
  font-size: 11px;
  color: #fff;
  background-color: rgb(15 23 42 / 70%);
  border-radius: 999px;
}

.goods-card__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 6px;
  padding: 12px 14px 14px;
}

.goods-card__name {
  display: -webkit-box;
  overflow: hidden;
  font-size: 14px;
  line-height: 1.45;
  color: #0f172a;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.goods-card__meta {
  overflow: hidden;
  font-size: 11.5px;
  color: #94a3b8;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-card__foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: auto;
}

.goods-card__price {
  font-size: 18px;
  font-weight: 700;
  color: #dc2626;
}

.goods-card__price small {
  font-size: 11px;
  font-weight: 400;
  color: #94a3b8;
}

.goods-card__sales {
  font-size: 11.5px;
  color: #94a3b8;
}

.goods-card__cart .el-button {
  width: 100%;
}

.goods-list-pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (width <= 1200px) {
  .goods-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (width <= 900px) {
  .goods-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (width <= 560px) {
  .goods-grid {
    grid-template-columns: 1fr;
  }

  .goods-filter {
    padding: 12px;
  }

  .goods-filter__search {
    max-width: none;
  }
}
</style>
