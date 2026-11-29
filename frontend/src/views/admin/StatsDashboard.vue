<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  getAdminOrderStatusStats,
  getAdminStats,
  getAdminTrend,
  getGoodsRanking
} from '@/api/stats'
import { formatMoney } from '@/utils'

const loading = ref(false)
const loadError = ref('')
const stats = ref(null)
const ranking = ref([])
const statusStats = ref([])
const trend = ref([])

const statCards = computed(() => {
  const data = stats.value || {}
  return [
    {
      key: 'users',
      label: '用户总数',
      value: data.userCount ?? '—',
      unit: '人',
      hint: '含管理员与封禁用户'
    },
    {
      key: 'goods',
      label: '商品总数',
      value: data.goodsCount ?? '—',
      unit: '件',
      hint: '仅统计未删除商品'
    },
    {
      key: 'orders',
      label: '有效订单',
      value: data.orderCount ?? '—',
      unit: '单',
      hint: '已付款 / 待发货 / 已发货 / 已完成'
    },
    {
      key: 'sales',
      label: '总销售额',
      value: data.totalSales != null ? `¥${formatMoney(data.totalSales)}` : '—',
      unit: '',
      hint: '与有效订单同口径'
    }
  ]
})

const maxSales = computed(() =>
  ranking.value.reduce((max, item) => Math.max(max, Number(item.salesNum || 0)), 1)
)

const statusTotal = computed(() =>
  statusStats.value.reduce((total, item) => total + Number(item.count || 0), 0)
)

const maxTrendOrders = computed(() =>
  trend.value.reduce((max, item) => Math.max(max, Number(item.orderCount || 0)), 1)
)

const maxTrendSales = computed(() =>
  trend.value.reduce((max, item) => Math.max(max, Number(item.salesAmount || 0)), 1)
)

// 并行加载概览、排行、状态分布和趋势数据。
async function loadAll() {
  loading.value = true
  loadError.value = ''
  try {
    const [statsData, rankingData, statusData, trendData] = await Promise.all([
      getAdminStats({ silent: true }),
      getGoodsRanking(10, { silent: true }),
      getAdminOrderStatusStats({ silent: true }),
      getAdminTrend(7, { silent: true })
    ])
    stats.value = statsData || null
    ranking.value = Array.isArray(rankingData) ? rankingData : []
    statusStats.value = Array.isArray(statusData) ? statusData : []
    trend.value = Array.isArray(trendData) ? trendData : []
  } catch (e) {
    loadError.value = '统计数据加载失败，请确认后端（8080）已启动'
    stats.value = null
    ranking.value = []
    statusStats.value = []
    trend.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载全部统计数据。
onMounted(loadAll)

// 计算排行条宽度百分比，保证最小值可见。
function barWidth(item) {
  const percent = (Number(item.salesNum || 0) / maxSales.value) * 100
  return `${Math.max(percent, item.salesNum > 0 ? 6 : 0)}%`
}

// 计算订单状态占比，保留 1 位小数。
function statusPercent(item) {
  if (!statusTotal.value) return '0%'
  const percent = (Number(item.count || 0) / statusTotal.value) * 100
  return `${Number(percent.toFixed(1))}%`
}

// 把 yyyy-MM-dd 截成 MM-dd 用于图表坐标。
function shortDate(date) {
  return date ? date.slice(5) : ''
}

// 计算趋势柱高度百分比，保证非零值可见。
function trendBarHeight(value, max) {
  const percent = (Number(value || 0) / max) * 100
  return `${Math.max(percent, Number(value) > 0 ? 5 : 0)}%`
}
</script>

<template>
  <div class="admin-page stats-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">数据统计</h1>
        <p class="admin-page__desc">
          全站用户、商品、有效订单与销售额概览，以及按已付款口径统计的热门商品销量排行。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-button :loading="loading" @click="loadAll">刷新数据</el-button>
      </div>
    </header>

    <el-alert
      v-if="loadError"
      class="admin-error"
      type="warning"
      :closable="false"
      show-icon
      :title="loadError"
    >
      <el-button size="small" @click="loadAll">重新加载</el-button>
    </el-alert>

    <div v-loading="loading">
      <section class="stats-cards">
        <article
          v-for="card in statCards"
          :key="card.key"
          class="stat-card"
          :class="`stat-card--${card.key}`"
        >
          <span class="stat-card__label">{{ card.label }}</span>
          <strong class="stat-card__value">
            {{ card.value }}<small v-if="card.unit">{{ card.unit }}</small>
          </strong>
          <span class="stat-card__hint">{{ card.hint }}</span>
        </article>
      </section>

      <section class="stats-panels">
        <article class="admin-card stats-panel">
          <header class="stats-panel__head">
            <div>
              <h2 class="stats-panel__title">订单状态分布</h2>
              <p class="stats-panel__sub">全部订单按状态统计，共 {{ statusTotal }} 单</p>
            </div>
            <el-tag type="info" effect="plain" round>{{ statusStats.length }} 种状态</el-tag>
          </header>

          <div class="status-bar">
            <span
              v-for="item in statusStats"
              :key="item.status"
              class="status-bar__seg"
              :class="`status-bar__seg--${item.status}`"
              :style="{ width: statusPercent(item) }"
              :title="`${item.statusName} ${item.count} 单`"
            ></span>
          </div>

          <div class="status-list">
            <div
              v-for="item in statusStats"
              :key="item.status"
              class="status-item"
              :class="`status-item--${item.status}`"
            >
              <span class="status-item__dot"></span>
              <span class="status-item__name">{{ item.statusName }}</span>
              <strong class="status-item__count">{{ item.count }}</strong>
              <span class="status-item__percent">{{ statusPercent(item) }}</span>
            </div>
          </div>
        </article>

        <article class="admin-card stats-panel">
          <header class="stats-panel__head">
            <div>
              <h2 class="stats-panel__title">近 7 日趋势</h2>
              <p class="stats-panel__sub">订单数按创建时间统计；销售额只统计已付款订单</p>
            </div>
            <el-tag type="success" effect="plain" round>7 天</el-tag>
          </header>

          <div class="trend-block">
            <div class="trend-block__head">
              <span>订单数</span>
              <small>单</small>
            </div>
            <div class="trend-bars">
              <div v-for="item in trend" :key="item.date" class="trend-col">
                <span class="trend-col__value">{{ item.orderCount }}</span>
                <span class="trend-col__track">
                  <span
                    class="trend-col__bar trend-col__bar--orders"
                    :style="{ height: trendBarHeight(item.orderCount, maxTrendOrders) }"
                    :title="`${item.date}：${item.orderCount} 单`"
                  ></span>
                </span>
                <span class="trend-col__date">{{ shortDate(item.date) }}</span>
              </div>
            </div>
          </div>

          <div class="trend-block">
            <div class="trend-block__head">
              <span>销售额</span>
              <small>元</small>
            </div>
            <div class="trend-bars">
              <div v-for="item in trend" :key="item.date" class="trend-col">
                <span class="trend-col__value trend-col__value--money">
                  {{ item.salesAmount > 0 ? `¥${formatMoney(item.salesAmount)}` : '0' }}
                </span>
                <span class="trend-col__track">
                  <span
                    class="trend-col__bar trend-col__bar--sales"
                    :style="{ height: trendBarHeight(item.salesAmount, maxTrendSales) }"
                    :title="`${item.date}：¥${formatMoney(item.salesAmount)}`"
                  ></span>
                </span>
                <span class="trend-col__date">{{ shortDate(item.date) }}</span>
              </div>
            </div>
          </div>
        </article>
      </section>

      <section class="admin-card stats-ranking">
        <header class="stats-ranking__head">
          <div>
            <h2 class="stats-ranking__title">热门商品销量排行</h2>
            <p class="stats-ranking__sub">
              只统计已付款口径（待发货 / 已发货 / 已完成）的销售件数，最多展示 10 件
            </p>
          </div>
          <el-tag type="success" effect="plain" round>TOP {{ ranking.length }}</el-tag>
        </header>

        <el-empty
          v-if="!loading && !ranking.length"
          description="暂无销量数据"
          :image-size="80"
        />

        <div v-else class="rank-list">
          <article
            v-for="item in ranking"
            :key="item.goodsId"
            class="rank-row"
            :class="{ 'is-top': item.rank <= 3 }"
          >
            <span class="rank-row__no">{{ item.rank }}</span>
            <span class="rank-row__name">{{ item.goodsName }}</span>
            <span class="rank-row__bar">
              <span class="rank-row__bar-fill" :style="{ width: barWidth(item) }"></span>
            </span>
            <span class="rank-row__value">{{ item.salesNum }} 件</span>
          </article>
        </div>

        <p class="stats-ranking__note">
          口径说明：数据来自阶段9统计接口 `GET /api/admin/stats` 与 `GET /api/stats/goods/ranking`；
          待付款、已取消订单不计入销售额与销量。
        </p>
      </section>
    </div>
  </div>
</template>

<style scoped lang="scss">
.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 18px 20px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.stat-card__label {
  font-size: 12.5px;
  color: #64748b;
}

.stat-card__value {
  font-family: var(--farm-font-mono);
  font-size: 28px;
  font-weight: 700;
  color: #0f172a;
}

.stat-card__value small {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}

.stat-card__hint {
  font-size: 11.5px;
  color: #94a3b8;
}

.stat-card--users {
  border-top: 3px solid #10b981;
}

.stat-card--goods {
  border-top: 3px solid #0ea5e9;
}

.stat-card--orders {
  border-top: 3px solid #f59e0b;
}

.stat-card--sales {
  border-top: 3px solid #ef4444;
}

.stat-card--sales .stat-card__value {
  color: #dc2626;
}

.stats-panels {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.stats-panel {
  min-width: 0;
  padding: 18px 20px;
}

.stats-panel__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

.stats-panel__title {
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.stats-panel__sub {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.status-bar {
  display: flex;
  gap: 2px;
  height: 12px;
  overflow: hidden;
  background-color: #f1f5f9;
  border-radius: 999px;
}

.status-bar__seg {
  display: block;
  height: 100%;
  transition: width 0.5s ease;
}

.status-bar__seg--0 {
  background: #f59e0b;
}

.status-bar__seg--1 {
  background: #0ea5e9;
}

.status-bar__seg--2 {
  background: #6366f1;
}

.status-bar__seg--3 {
  background: #10b981;
}

.status-bar__seg--4 {
  background: #cbd5e1;
}

.status-list {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 8px;
  margin-top: 14px;
}

.status-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 9px 10px;
  background-color: #f8fafc;
  border-radius: 9px;
}

.status-item__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.status-item--0 .status-item__dot {
  background: #f59e0b;
}

.status-item--1 .status-item__dot {
  background: #0ea5e9;
}

.status-item--2 .status-item__dot {
  background: #6366f1;
}

.status-item--3 .status-item__dot {
  background: #10b981;
}

.status-item--4 .status-item__dot {
  background: #cbd5e1;
}

.status-item__name {
  overflow: hidden;
  font-size: 11px;
  color: #64748b;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-item__count {
  font-family: var(--farm-font-mono);
  font-size: 17px;
  color: #0f172a;
}

.status-item__percent {
  font-size: 10px;
  color: #94a3b8;
}

.trend-block + .trend-block {
  margin-top: 14px;
}

.trend-block__head {
  display: flex;
  gap: 6px;
  align-items: baseline;
  font-size: 12px;
  color: #475569;
}

.trend-block__head small {
  font-size: 10px;
  color: #94a3b8;
}

.trend-bars {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 7px;
  margin-top: 6px;
}

.trend-col {
  display: flex;
  flex-direction: column;
  gap: 3px;
  align-items: center;
  min-width: 0;
}

.trend-col__value {
  width: 100%;
  overflow: hidden;
  font-family: var(--farm-font-mono);
  font-size: 10px;
  color: #64748b;
  text-align: center;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.trend-col__value--money {
  font-size: 9.5px;
  color: #047857;
}

.trend-col__track {
  display: flex;
  align-items: flex-end;
  width: 100%;
  height: 84px;
  overflow: hidden;
  background-color: #f8fafc;
  border-radius: 5px;
}

.trend-col__bar {
  display: block;
  width: 100%;
  border-radius: 5px 5px 0 0;
  transition: height 0.5s ease;
}

.trend-col__bar--orders {
  background: linear-gradient(180deg, #7dd3fc, #0ea5e9);
}

.trend-col__bar--sales {
  background: linear-gradient(180deg, #6ee7b7, #059669);
}

.trend-col__date {
  font-size: 9.5px;
  color: #94a3b8;
  white-space: nowrap;
}

.stats-ranking {
  padding: 18px 20px;
}

.stats-ranking__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}

.stats-ranking__title {
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.stats-ranking__sub {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rank-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.rank-row__no {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 24px;
  height: 24px;
  font-family: var(--farm-font-mono);
  font-size: 12px;
  font-weight: 700;
  color: #64748b;
  background-color: #f1f5f9;
  border-radius: 50%;
}

.rank-row.is-top .rank-row__no {
  color: #fff;
  background: linear-gradient(135deg, #34d399, #059669);
}

.rank-row__name {
  flex-shrink: 0;
  width: 180px;
  overflow: hidden;
  font-size: 13px;
  color: #334155;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-row__bar {
  flex: 1;
  height: 10px;
  overflow: hidden;
  background-color: #f1f5f9;
  border-radius: 999px;
}

.rank-row__bar-fill {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #34d399, #059669);
  border-radius: 999px;
  transition: width 0.6s ease;
}

.rank-row__value {
  flex-shrink: 0;
  width: 70px;
  font-size: 12.5px;
  color: #64748b;
  text-align: right;
}

.stats-ranking__note {
  padding-top: 12px;
  margin-top: 16px;
  font-size: 11.5px;
  line-height: 1.7;
  color: #94a3b8;
  border-top: 1px dashed var(--farm-border);
}

@media (width <= 1200px) {
  .stats-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (width <= 1100px) {
  .stats-panels {
    grid-template-columns: 1fr;
  }
}

@media (width <= 640px) {
  .stats-cards {
    grid-template-columns: 1fr;
  }

  .rank-row__name {
    width: 110px;
  }

  .status-list {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .status-item:last-child {
    grid-column: span 2;
  }

  .trend-col__value {
    font-size: 9px;
  }

  .trend-col__value--money {
    font-size: 8px;
  }
}
</style>
