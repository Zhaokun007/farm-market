<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getFarmerStats } from '@/api/stats'
import { getFarmerOrderList } from '@/api/order'
import { getFarmerAfterSales } from '@/api/afterSale'
import { formatMoney } from '@/utils'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const loadError = ref('')
const stats = ref({
  myGoodsCount: 0,
  mySales: 0,
  myIncome: 0
})
const pendingShipCount = ref(0)
const pendingAfterSaleCount = ref(0)

const cards = computed(() => [
  {
    key: 'goods',
    label: '我的商品',
    value: stats.value.myGoodsCount ?? 0,
    unit: '件',
    hint: '未删除商品，可继续发布或下架',
    tone: 'goods',
    path: '/farmer/goods'
  },
  {
    key: 'sales',
    label: '累计销量',
    value: stats.value.mySales ?? 0,
    unit: '件',
    hint: '按已付款订单明细统计',
    tone: 'sales',
    path: '/farmer/orders'
  },
  {
    key: 'income',
    label: '累计收入',
    value: `¥${formatMoney(stats.value.myIncome)}`,
    unit: '',
    hint: '待发货 / 已发货 / 已完成订单',
    tone: 'income',
    path: '/farmer/orders'
  }
])

const tasks = computed(() => [
  {
    key: 'ship',
    label: '待发货订单',
    value: pendingShipCount.value,
    unit: '单',
    hint: '买家已付款，等待填写物流单号',
    action: '去发货',
    path: '/farmer/orders',
    tone: 'ship'
  },
  {
    key: 'after-sale',
    label: '待处理售后',
    value: pendingAfterSaleCount.value,
    unit: '条',
    hint: '买家提交售后申请，等待处理',
    action: '去处理',
    path: '/farmer/after-sales',
    tone: 'after-sale'
  }
])

const shortcuts = [
  { label: '发布商品', desc: '拍照、填写产地与价格', path: '/farmer/goods/create', icon: '＋' },
  { label: '商品管理', desc: '编辑、上下架、删除商品', path: '/farmer/goods', icon: '商' },
  { label: '销售订单', desc: '筛选订单、发货、导出 Excel', path: '/farmer/orders', icon: '单' },
  { label: '留言回复', desc: '回复买家商品留言', path: '/farmer/messages', icon: '言' }
]

// 并行加载经营统计、待发货数和待处理售后数。
async function loadDashboard() {
  loading.value = true
  loadError.value = ''
  const [statsResult, orderResult, afterSaleResult] = await Promise.allSettled([
    getFarmerStats({ silent: true }),
    getFarmerOrderList({ pageNum: 1, pageSize: 1, orderStatus: 1 }, { silent: true }),
    getFarmerAfterSales({ status: 0 }, { silent: true })
  ])

  if (statsResult.status === 'fulfilled' && statsResult.value) {
    stats.value = {
      myGoodsCount: statsResult.value.myGoodsCount ?? 0,
      mySales: statsResult.value.mySales ?? 0,
      myIncome: statsResult.value.myIncome ?? 0
    }
  }
  if (orderResult.status === 'fulfilled' && orderResult.value) {
    pendingShipCount.value = orderResult.value.total ?? 0
  }
  if (afterSaleResult.status === 'fulfilled' && Array.isArray(afterSaleResult.value)) {
    pendingAfterSaleCount.value = afterSaleResult.value.filter((item) => item.status === 0).length
  }

  if (statsResult.status === 'rejected') {
    loadError.value = '经营数据加载失败，请确认后端（8080）已启动'
  }
  loading.value = false
}

// 首次挂载时加载工作台数据。
onMounted(loadDashboard)

// 跳转到指定工作台页面。
function go(path) {
  router.push(path)
}
</script>

<template>
  <div class="admin-page farmer-dashboard">
    <header class="admin-page__head dashboard-head">
      <div>
        <h1 class="admin-page__title">工作台概览</h1>
        <p class="admin-page__desc">
          {{ userStore.displayName }}，欢迎回来。这里汇总店铺商品、销量、收入与待办事项。
        </p>
      </div>
      <div class="dashboard-head__actions">
        <el-button @click="loadDashboard">刷新数据</el-button>
        <el-button type="primary" @click="go('/farmer/goods/create')">发布商品</el-button>
      </div>
    </header>

    <el-alert
      v-if="loadError"
      class="dashboard-error"
      type="warning"
      :closable="false"
      show-icon
      :title="loadError"
    />

    <section v-loading="loading" class="stat-grid">
      <article
        v-for="card in cards"
        :key="card.key"
        class="stat-card"
        :class="`stat-card--${card.tone}`"
        @click="go(card.path)"
      >
        <span class="stat-card__label">{{ card.label }}</span>
        <strong class="stat-card__value">
          {{ card.value }}<small v-if="card.unit">{{ card.unit }}</small>
        </strong>
        <span class="stat-card__hint">{{ card.hint }}</span>
      </article>
    </section>

    <section class="dashboard-grid">
      <div class="dashboard-panel">
        <header class="dashboard-panel__head">
          <div>
            <h2>待办事项</h2>
            <p>优先处理待发货订单与待处理售后，避免买家等待。</p>
          </div>
        </header>

        <div class="task-list">
          <button
            v-for="task in tasks"
            :key="task.key"
            type="button"
            class="task-item"
            :class="`task-item--${task.tone}`"
            @click="go(task.path)"
          >
            <span class="task-item__main">
              <strong>{{ task.label }}</strong>
              <small>{{ task.hint }}</small>
            </span>
            <span class="task-item__value">{{ task.value }}<small>{{ task.unit }}</small></span>
            <span class="task-item__action">{{ task.action }} →</span>
          </button>
        </div>
      </div>

      <div class="dashboard-panel">
        <header class="dashboard-panel__head">
          <div>
            <h2>快捷入口</h2>
            <p>常用操作一键直达。</p>
          </div>
        </header>

        <div class="shortcut-grid">
          <button
            v-for="item in shortcuts"
            :key="item.path"
            type="button"
            class="shortcut-card"
            @click="go(item.path)"
          >
            <span class="shortcut-card__icon">{{ item.icon }}</span>
            <span>
              <strong>{{ item.label }}</strong>
              <small>{{ item.desc }}</small>
            </span>
          </button>
        </div>
      </div>
    </section>

    <section class="dashboard-note">
      <strong>统计口径</strong>
      <p>
        销量和收入只统计已付款订单（待发货 / 已发货 / 已完成）；待付款、已取消订单不计入。
        数据来自 <code>GET /api/stats/farmer</code>，订单与售后数量来自农户订单/售后列表接口。
      </p>
    </section>
  </div>
</template>

<style scoped lang="scss">
.dashboard-head {
  align-items: flex-start;
}

.dashboard-head__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.dashboard-error {
  margin-bottom: 14px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 20px;
  text-align: left;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
  transition: transform 0.2s, box-shadow 0.2s;
}

.stat-card:hover {
  box-shadow: var(--farm-card-shadow);
  transform: translateY(-2px);
}

.stat-card--goods {
  border-top: 3px solid #0ea5e9;
}

.stat-card--sales {
  border-top: 3px solid #f59e0b;
}

.stat-card--income {
  border-top: 3px solid #10b981;
}

.stat-card__label {
  font-size: 13px;
  color: #64748b;
}

.stat-card__value {
  font-family: var(--farm-font-mono);
  font-size: 30px;
  font-weight: 700;
  color: #0f172a;
}

.stat-card__value small {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}

.stat-card--income .stat-card__value {
  color: #047857;
}

.stat-card__hint {
  font-size: 12px;
  color: #94a3b8;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(0, 0.9fr);
  gap: 16px;
}

.dashboard-panel {
  padding: 18px 20px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.dashboard-panel__head {
  margin-bottom: 14px;
}

.dashboard-panel__head h2 {
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.dashboard-panel__head p {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.task-item {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 14px 16px;
  font: inherit;
  color: inherit;
  text-align: left;
  cursor: pointer;
  background-color: #f8fafc;
  border: 1px solid transparent;
  border-radius: 12px;
  transition: background-color 0.2s, border-color 0.2s;
}

.task-item:hover {
  background-color: #f0fdf4;
  border-color: #bbf7d0;
}

.task-item__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.task-item__main strong {
  font-size: 14px;
  color: #0f172a;
}

.task-item__main small {
  overflow: hidden;
  font-size: 11.5px;
  color: #94a3b8;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.task-item__value {
  flex-shrink: 0;
  font-family: var(--farm-font-mono);
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
}

.task-item__value small {
  margin-left: 2px;
  font-size: 11px;
  color: #94a3b8;
}

.task-item__action {
  flex-shrink: 0;
  font-size: 12px;
  color: #059669;
}

.task-item--ship .task-item__value {
  color: #d97706;
}

.task-item--after-sale .task-item__value {
  color: #dc2626;
}

.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.shortcut-card {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 13px;
  font: inherit;
  color: inherit;
  text-align: left;
  cursor: pointer;
  background-color: #f8fafc;
  border: 1px solid transparent;
  border-radius: 12px;
  transition: background-color 0.2s, border-color 0.2s;
}

.shortcut-card:hover {
  background-color: #f0fdf4;
  border-color: #bbf7d0;
}

.shortcut-card__icon {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 34px;
  height: 34px;
  font-size: 16px;
  font-weight: 700;
  color: #047857;
  background-color: #d1fae5;
  border-radius: 10px;
}

.shortcut-card strong {
  display: block;
  font-size: 13px;
  color: #0f172a;
}

.shortcut-card small {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  color: #94a3b8;
}

.dashboard-note {
  padding: 14px 18px;
  margin-top: 16px;
  font-size: 12px;
  color: #64748b;
  background-color: #f8fafc;
  border: 1px solid var(--farm-border);
  border-radius: 12px;
}

.dashboard-note strong {
  color: #0f172a;
}

.dashboard-note p {
  margin-top: 4px;
}

.dashboard-note code {
  padding: 1px 4px;
  font-size: 11px;
  background-color: #e2e8f0;
  border-radius: 4px;
}

@media (width <= 1000px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@media (width <= 640px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }

  .stat-card__value {
    font-size: 25px;
  }

  .shortcut-grid {
    grid-template-columns: 1fr;
  }

  .task-item {
    flex-wrap: wrap;
  }

  .task-item__action {
    width: 100%;
    padding-left: 0;
  }
}
</style>
