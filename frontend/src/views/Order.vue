<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelOrder,
  getBuyerOrderList,
  getOrderDetail,
  payOrder,
  receiveOrder
} from '@/api/order'
import { applyAfterSale, getMyAfterSales } from '@/api/afterSale'
import OrderDetailDrawer from '@/components/order/OrderDetailDrawer.vue'
import { useUserStore } from '@/store/user'
import {
  AFTER_SALE_STATUS,
  AFTER_SALE_STATUS_TAG,
  AFTER_SALE_TYPES,
  ORDER_STATUS,
  ORDER_STATUS_TAG
} from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

const router = useRouter()
const userStore = useUserStore()
const isBuyer = computed(() => userStore.isBuyer)

const statusTabs = [
  { name: 'all', label: '全部' },
  { name: '0', label: '待付款' },
  { name: '1', label: '待发货' },
  { name: '2', label: '已发货' },
  { name: '3', label: '已完成' },
  { name: '4', label: '已取消' },
  { name: 'after-sale', label: '退款/售后' }
]

const activeStatus = ref('all')
const isAfterSaleTab = computed(() => activeStatus.value === 'after-sale')
const loading = ref(false)
const loadError = ref('')
const orders = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 5
const actionLoading = ref(null)

// 按状态分页加载当前买家的订单。
async function loadOrders() {
  if (!isBuyer.value) return
  loading.value = true
  loadError.value = ''
  try {
    const page = await getBuyerOrderList(
      {
        pageNum: pageNum.value,
        pageSize,
        orderStatus: activeStatus.value === 'all' ? undefined : Number(activeStatus.value)
      },
      { silent: true }
    )
    orders.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    loadError.value = '订单加载失败，请确认后端（8080）已启动'
    orders.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载订单和售后记录。
onMounted(() => {
  loadOrders()
  loadAfterSales()
})

// ---------------- 售后 ----------------
const afterSales = ref([])
const afterSalesLoading = ref(false)
const afterSalesError = ref('')
const afterSaleOrders = ref({})

const afterSaleByOrder = computed(() => {
  const map = {}
  // 后端按申请时间倒序返回，同一订单保留最新一条
  for (const item of afterSales.value) {
    if (!map[item.orderId]) map[item.orderId] = item
  }
  return map
})

const headerCountText = computed(() => {
  if (!isBuyer.value) return ''
  if (isAfterSaleTab.value) {
    return afterSales.value.length ? `共 ${afterSales.value.length} 条售后` : ''
  }
  return total.value ? `共 ${total.value} 单` : ''
})

// 加载当前买家的售后记录。
async function loadAfterSales() {
  if (!isBuyer.value) return
  afterSalesLoading.value = true
  afterSalesError.value = ''
  try {
    const data = await getMyAfterSales({ silent: true })
    afterSales.value = Array.isArray(data) ? data : []
    enrichAfterSaleOrders()
  } catch (e) {
    afterSales.value = []
    afterSalesError.value = '售后记录加载失败，请确认后端（8080）已启动'
  } finally {
    afterSalesLoading.value = false
  }
}

// 批量补全售后记录对应的订单详情，供售后页签展示。
async function enrichAfterSaleOrders() {
  const ids = [...new Set(afterSales.value.map((item) => item.orderId))].filter(
    (id) => !afterSaleOrders.value[id]
  )
  await Promise.all(
    ids.map(async (id) => {
      try {
        const order = await getOrderDetail(id, { silent: true })
        if (order) {
          afterSaleOrders.value = { ...afterSaleOrders.value, [id]: order }
        }
      } catch (e) {
        // 订单详情加载失败时售后记录仍可展示
      }
    })
  )
}

// 打开售后记录对应订单的详情。
async function openAfterSaleOrder(record) {
  let order = afterSaleOrders.value[record.orderId]
  if (!order) {
    try {
      order = await getOrderDetail(record.orderId, { silent: true })
      if (order) {
        afterSaleOrders.value = { ...afterSaleOrders.value, [record.orderId]: order }
      }
    } catch (e) {
      // 下方统一提示
    }
  }
  if (order) {
    openDetail(order)
  } else {
    ElMessage.warning('订单详情加载失败，请稍后重试')
  }
}

// 被拒绝的售后，在订单仍可售后时允许重新申请。
function canReapplyAfterSale(record) {
  if (record.status !== 2) return false
  const order = afterSaleOrders.value[record.orderId]
  return Boolean(order && canApplyAfterSale(order))
}

// 订单已付款且没有处理中或已通过的售后时可申请。
function canApplyAfterSale(order) {
  if (![1, 2, 3].includes(order.orderStatus)) return false
  const record = afterSaleByOrder.value[order.id]
  return !record || record.status === 2
}

const afterSaleVisible = ref(false)
const afterSaleOrder = ref(null)
const afterSaleSubmitting = ref(false)
const afterSaleForm = reactive({
  type: 'REFUND',
  reason: ''
})

// 打开发起售后弹窗并重置表单。
function openAfterSale(order) {
  afterSaleOrder.value = order
  afterSaleForm.type = 'REFUND'
  afterSaleForm.reason = ''
  afterSaleVisible.value = true
}

// 校验原因后提交售后申请。
async function submitAfterSale() {
  if (!afterSaleOrder.value) return
  const reason = afterSaleForm.reason.trim()
  if (!reason) {
    ElMessage.warning('请填写售后原因')
    return
  }

  afterSaleSubmitting.value = true
  try {
    await applyAfterSale({
      orderId: afterSaleOrder.value.id,
      type: afterSaleForm.type,
      reason
    })
    ElMessage.success('售后申请已提交，等待处理')
    afterSaleVisible.value = false
    await loadAfterSales()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    afterSaleSubmitting.value = false
  }
}

// 切换订单状态页签并加载对应数据。
function switchStatus(name) {
  if (activeStatus.value === name) return
  activeStatus.value = name
  pageNum.value = 1
  if (name === 'after-sale') {
    loadAfterSales()
  } else {
    loadOrders()
  }
}

// 切换页码并重新加载订单。
function handlePageChange(page) {
  pageNum.value = page
  loadOrders()
}

// 统计订单商品总件数。
function orderNum(order) {
  return (order.items || []).reduce((sum, item) => sum + Number(item.num || 0), 0)
}

// ---------------- 详情 ----------------
const detailVisible = ref(false)
const detailOrder = ref(null)

// 打开订单详情抽屉。
function openDetail(order) {
  detailOrder.value = order
  detailVisible.value = true
}

// ---------------- 状态操作 ----------------
// 二次确认后模拟支付订单。
async function pay(order) {
  try {
    await ElMessageBox.confirm(
      `当前为模拟支付，确认支付订单「${order.orderNo}」金额 ¥${formatMoney(order.totalPrice)} 吗？`,
      '付款确认',
      { type: 'info', confirmButtonText: '确认支付', cancelButtonText: '再想想' }
    )
  } catch (e) {
    return
  }

  actionLoading.value = order.id
  try {
    await payOrder(order.id)
    ElMessage.success('支付成功，等待农户发货')
    loadOrders()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    actionLoading.value = null
  }
}

// 二次确认后取消待付款订单。
async function cancel(order) {
  try {
    await ElMessageBox.confirm(
      '取消后商品库存会回补，确定取消该订单吗？',
      '取消订单',
      { type: 'warning', confirmButtonText: '取消订单', cancelButtonText: '保留订单' }
    )
  } catch (e) {
    return
  }

  actionLoading.value = order.id
  try {
    await cancelOrder(order.id)
    ElMessage.success('订单已取消')
    loadOrders()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    actionLoading.value = null
  }
}

// 二次确认后确认收货。
async function receive(order) {
  try {
    await ElMessageBox.confirm('确认已经收到货了吗？确认后订单将完成。', '确认收货', {
      type: 'info',
      confirmButtonText: '确认收货',
      cancelButtonText: '还没收到'
    })
  } catch (e) {
    return
  }

  actionLoading.value = order.id
  try {
    await receiveOrder(order.id)
    ElMessage.success('已确认收货，感谢支持农户')
    loadOrders()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    actionLoading.value = null
  }
}
</script>

<template>
  <section class="app-container page order-page">
    <header class="order-page__head">
      <div>
        <h1 class="page-title">我的订单</h1>
        <p class="page-desc">查看订单进度与退款/售后记录；待付款订单可以付款或取消。</p>
      </div>
      <el-tag v-if="headerCountText" type="success" effect="plain" round>
        {{ headerCountText }}
      </el-tag>
    </header>

    <el-result
      v-if="!userStore.isLogin"
      icon="warning"
      title="请先登录"
      sub-title="登录后即可查看订单"
    />

    <el-result
      v-else-if="!isBuyer && userStore.isFarmer"
      icon="info"
      title="农户销售订单"
      sub-title="农户订单将在农户工作台处理（阶段11 上线），当前可在管理后台查看全量订单。"
    >
      <template #extra>
        <el-button @click="router.push('/')">返回首页</el-button>
      </template>
    </el-result>

    <el-result
      v-else-if="!isBuyer && userStore.isAdmin"
      icon="info"
      title="买家订单页仅对买家开放"
      sub-title="管理员请在管理后台查看全量订单与导出。"
    >
      <template #extra>
        <el-button type="primary" @click="router.push('/admin/farmer-orders')">
          前往后台订单
        </el-button>
      </template>
    </el-result>

    <template v-else>
      <div class="order-tabs">
        <button
          v-for="tab in statusTabs"
          :key="tab.name"
          type="button"
          class="order-tab"
          :class="{ 'is-active': activeStatus === tab.name }"
          @click="switchStatus(tab.name)"
        >
          {{ tab.label }}
        </button>
      </div>

      <template v-if="isAfterSaleTab">
        <div class="after-sale-toolbar">
          <span class="after-sale-toolbar__text">
            退款/售后记录 · 农户或管理员处理后会同步到这里
          </span>
          <el-button size="small" @click="loadAfterSales">刷新</el-button>
        </div>

        <el-alert
          v-if="afterSalesError"
          class="order-page__error"
          type="warning"
          :closable="false"
          show-icon
          :title="afterSalesError"
        >
          <el-button size="small" @click="loadAfterSales">重新加载</el-button>
        </el-alert>

        <div v-loading="afterSalesLoading" class="after-sale-list">
          <el-empty
            v-if="!afterSalesLoading && !afterSales.length"
            description="还没有退款/售后记录"
          >
            <el-button type="primary" plain @click="switchStatus('all')">
              查看全部订单
            </el-button>
            <p class="after-sale-empty-tip">在订单卡片上点击「申请售后」即可提交申请</p>
          </el-empty>

          <article v-for="record in afterSales" :key="record.id" class="after-sale-card">
            <header class="after-sale-card__head">
              <div class="after-sale-card__no">
                <span>订单号</span>
                <strong>{{ record.orderNo }}</strong>
              </div>
              <span class="after-sale-card__time">{{ record.createTime }}</span>
              <el-tag :type="AFTER_SALE_STATUS_TAG[record.status]" effect="plain">
                售后 · {{ AFTER_SALE_STATUS[record.status] }}
              </el-tag>
            </header>

            <div class="after-sale-card__body">
              <p class="after-sale-card__line">
                <el-tag size="small" effect="plain" type="info">
                  {{ AFTER_SALE_TYPES[record.type] || record.type }}
                </el-tag>
                <span>申请原因：{{ record.reason }}</span>
              </p>

              <p v-if="record.handleRemark" class="after-sale-card__remark">
                <strong>处理说明：</strong>{{ record.handleRemark }}
              </p>

              <div v-if="afterSaleOrders[record.orderId]" class="after-sale-goods">
                <div
                  v-for="item in afterSaleOrders[record.orderId].items || []"
                  :key="item.goodsId + '-' + item.goodsName"
                  class="after-sale-goods__item"
                >
                  <el-image
                    class="after-sale-goods__image"
                    :src="resolveImageUrl(item.goodsImage)"
                    :alt="item.goodsName"
                    fit="cover"
                  >
                    <template #error>
                      <span class="after-sale-goods__placeholder">
                        {{ item.goodsName?.slice(0, 1) || '?' }}
                      </span>
                    </template>
                  </el-image>
                  <div class="after-sale-goods__info">
                    <strong>{{ item.goodsName }}</strong>
                    <small>¥{{ formatMoney(item.singlePrice) }} × {{ item.num }}</small>
                  </div>
                </div>
              </div>
            </div>

            <footer class="after-sale-card__foot">
              <span v-if="afterSaleOrders[record.orderId]" class="after-sale-card__meta">
                共 {{ orderNum(afterSaleOrders[record.orderId]) }} 件 · 合计
                ¥{{ formatMoney(afterSaleOrders[record.orderId].totalPrice) }}
              </span>
              <div class="after-sale-card__actions">
                <el-button
                  v-if="canReapplyAfterSale(record)"
                  size="small"
                  type="warning"
                  plain
                  @click="openAfterSale(afterSaleOrders[record.orderId])"
                >
                  再次申请
                </el-button>
                <el-button size="small" @click="openAfterSaleOrder(record)">
                  订单详情
                </el-button>
              </div>
            </footer>
          </article>
        </div>
      </template>

      <template v-else>
        <el-alert
          v-if="loadError"
        class="order-page__error"
        type="warning"
        :closable="false"
        show-icon
        :title="loadError"
      >
        <el-button size="small" @click="loadOrders">重新加载</el-button>
      </el-alert>

      <div v-loading="loading" class="order-list">
        <el-empty
          v-if="!loading && !orders.length"
          :description="
            activeStatus === 'all' ? '还没有订单，去挑点好物吧' : '这个状态下暂时没有订单'
          "
        >
          <el-button type="primary" @click="router.push('/')">去逛逛</el-button>
        </el-empty>

        <article v-for="order in orders" :key="order.id" class="order-card">
          <header class="order-card__head">
            <div class="order-card__no">
              <span>订单号</span>
              <strong>{{ order.orderNo }}</strong>
            </div>
            <span class="order-card__time">{{ order.createTime }}</span>
            <el-tag :type="ORDER_STATUS_TAG[order.orderStatus]" effect="plain">
              {{ ORDER_STATUS[order.orderStatus] }}
            </el-tag>
            <el-tooltip
              v-if="afterSaleByOrder[order.id]"
              placement="top"
              effect="light"
            >
              <template #content>
                <div class="after-sale-tip">
                  <p>
                    类型：{{ AFTER_SALE_TYPES[afterSaleByOrder[order.id].type] || afterSaleByOrder[order.id].type }}
                  </p>
                  <p>原因：{{ afterSaleByOrder[order.id].reason }}</p>
                  <p v-if="afterSaleByOrder[order.id].handleRemark">
                    处理说明：{{ afterSaleByOrder[order.id].handleRemark }}
                  </p>
                </div>
              </template>
              <el-tag
                :type="AFTER_SALE_STATUS_TAG[afterSaleByOrder[order.id].status]"
                effect="plain"
              >
                售后 · {{ AFTER_SALE_STATUS[afterSaleByOrder[order.id].status] }}
              </el-tag>
            </el-tooltip>
          </header>

          <div class="order-card__items">
            <div v-for="item in order.items" :key="item.goodsId + '-' + item.goodsName" class="order-item">
              <el-image
                class="order-item__image"
                :src="resolveImageUrl(item.goodsImage)"
                :alt="item.goodsName"
                fit="cover"
              >
                <template #error>
                  <span class="order-item__placeholder">
                    {{ item.goodsName?.slice(0, 1) || '?' }}
                  </span>
                </template>
              </el-image>
              <div class="order-item__info">
                <strong>{{ item.goodsName }}</strong>
                <p>{{ item.origin || '产地直供' }} · {{ item.unit }}</p>
              </div>
              <span class="order-item__price">
                ¥{{ formatMoney(item.singlePrice) }} × {{ item.num }}
              </span>
            </div>
          </div>

          <footer class="order-card__foot">
            <span class="order-card__meta">
              共 {{ orderNum(order) }} 件 · 农户 {{ order.farmerName }}
            </span>
            <span class="order-card__total">
              合计 <strong>¥{{ formatMoney(order.totalPrice) }}</strong>
            </span>
            <div class="order-card__actions">
              <el-button
                v-if="order.orderStatus === 0"
                type="primary"
                size="small"
                :loading="actionLoading === order.id"
                @click="pay(order)"
              >
                去付款
              </el-button>
              <el-button
                v-if="order.orderStatus === 0"
                size="small"
                :disabled="actionLoading === order.id"
                @click="cancel(order)"
              >
                取消订单
              </el-button>
              <el-button
                v-if="order.orderStatus === 2"
                type="success"
                size="small"
                :loading="actionLoading === order.id"
                @click="receive(order)"
              >
                确认收货
              </el-button>
              <el-button
                v-if="canApplyAfterSale(order)"
                size="small"
                type="warning"
                plain
                @click="openAfterSale(order)"
              >
                申请售后
              </el-button>
              <el-button size="small" @click="openDetail(order)">订单详情</el-button>
            </div>
          </footer>
        </article>
      </div>

      <div v-if="total > pageSize" class="order-pager">
        <el-pagination
          :current-page="pageNum"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="handlePageChange"
        />
      </div>
      </template>
    </template>

    <OrderDetailDrawer v-model="detailVisible" :order="detailOrder" />

    <el-dialog v-model="afterSaleVisible" title="申请售后" width="500px">
      <div v-if="afterSaleOrder" class="after-sale-summary">
        <strong>{{ afterSaleOrder.orderNo }}</strong>
        <p>
          共 {{ orderNum(afterSaleOrder) }} 件 · 合计 ¥{{ formatMoney(afterSaleOrder.totalPrice) }}
        </p>
      </div>

      <el-form label-position="top">
        <el-form-item label="售后类型" required>
          <el-select v-model="afterSaleForm.type" style="width: 100%">
            <el-option
              v-for="(label, key) in AFTER_SALE_TYPES"
              :key="key"
              :label="label"
              :value="key"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="售后原因" required>
          <el-input
            v-model="afterSaleForm.reason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请描述商品或订单遇到的问题，便于农户处理"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="afterSaleVisible = false">取消</el-button>
        <el-button type="primary" :loading="afterSaleSubmitting" @click="submitAfterSale">
          提交申请
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped lang="scss">
.order-page__head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}

.order-page__error {
  margin-bottom: 12px;
}

.order-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.order-tab {
  padding: 6px 16px;
  font: inherit;
  font-size: 13px;
  color: #475569;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 999px;
  transition: all 0.18s;
}

.order-tab:hover {
  color: #047857;
  border-color: rgb(16 185 129 / 55%);
}

.order-tab.is-active {
  font-weight: 600;
  color: #fff;
  background-color: #10b981;
  border-color: #10b981;
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 160px;
}

.order-card {
  padding: 16px 18px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.order-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--farm-border);
}

.order-card__no {
  display: flex;
  gap: 6px;
  align-items: baseline;
  font-size: 12px;
  color: #94a3b8;
}

.order-card__no strong {
  font-family: var(--farm-font-mono);
  font-size: 12.5px;
  color: #334155;
}

.order-card__time {
  margin-left: auto;
  font-size: 12px;
  color: #94a3b8;
}

.order-card__items {
  padding: 6px 0;
}

.order-item {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 8px 0;
}

.order-item + .order-item {
  border-top: 1px dashed #f1f5f9;
}

.order-item__image {
  flex-shrink: 0;
  width: 52px;
  height: 52px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 10px;
}

.order-item__placeholder {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  font-size: 18px;
  font-weight: 700;
  color: #047857;
}

.order-item__info {
  flex: 1;
  min-width: 0;
}

.order-item__info strong {
  display: block;
  overflow: hidden;
  font-size: 14px;
  color: var(--farm-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-item__info p {
  margin-top: 2px;
  font-size: 12px;
  color: #94a3b8;
}

.order-item__price {
  font-size: 12.5px;
  color: #64748b;
  white-space: nowrap;
}

.order-card__foot {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid var(--farm-border);
}

.order-card__meta {
  font-size: 12px;
  color: #94a3b8;
}

.order-card__total {
  margin-left: auto;
  font-size: 13px;
  color: #334155;
}

.after-sale-summary {
  padding: 10px 12px;
  margin-bottom: 14px;
  font-size: 12.5px;
  color: #64748b;
  background-color: #f8fafc;
  border-radius: 8px;
}

.after-sale-tip p {
  max-width: 320px;
  margin: 2px 0;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
}

.after-sale-summary strong {
  font-family: var(--farm-font-mono);
  font-size: 13px;
  color: #0f172a;
}

.after-sale-summary p {
  margin-top: 4px;
}

.order-card__total strong {
  font-size: 18px;
  color: #dc2626;
}

.order-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.order-pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

// ---------------- 退款/售后页签 ----------------
.after-sale-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  padding: 0 2px 12px;
  font-size: 12.5px;
  color: #64748b;
}

.after-sale-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 160px;
}

.after-sale-card {
  padding: 16px 18px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.after-sale-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--farm-border);
}

.after-sale-card__no {
  display: flex;
  gap: 6px;
  align-items: baseline;
  font-size: 12px;
  color: #94a3b8;
}

.after-sale-card__no strong {
  font-family: var(--farm-font-mono);
  font-size: 12.5px;
  color: #334155;
}

.after-sale-card__time {
  margin-left: auto;
  font-size: 12px;
  color: #94a3b8;
}

.after-sale-card__body {
  padding-top: 12px;
}

.after-sale-card__line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 13px;
  line-height: 1.7;
  color: #334155;
}

.after-sale-card__remark {
  padding: 8px 10px;
  margin-top: 8px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #365314;
  background-color: #f0fdf4;
  border-radius: 8px;
}

.after-sale-goods {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;
}

.after-sale-goods__item {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 8px 10px;
  background-color: #f8fafc;
  border-radius: 10px;
}

.after-sale-goods__image {
  width: 40px;
  height: 40px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 8px;
}

.after-sale-goods__placeholder {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  font-size: 14px;
  font-weight: 700;
  color: #047857;
}

.after-sale-goods__info strong {
  display: block;
  font-size: 12.5px;
  color: #334155;
}

.after-sale-goods__info small {
  font-size: 11.5px;
  color: #94a3b8;
}

.after-sale-card__foot {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  margin-top: 10px;
  border-top: 1px solid var(--farm-border);
}

.after-sale-card__meta {
  font-size: 12px;
  color: #94a3b8;
}

.after-sale-card__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.after-sale-empty-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

@media (width <= 640px) {
  .order-card,
  .after-sale-card {
    padding: 12px;
  }

  .order-card__time,
  .after-sale-card__time {
    margin-left: 0;
  }

  .order-card__total {
    margin-left: 0;
  }

  .after-sale-card__actions {
    margin-left: 0;
  }
}
</style>
