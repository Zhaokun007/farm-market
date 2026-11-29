<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  exportFarmerOrders,
  getFarmerOrderList,
  sendOrder
} from '@/api/order'
import OrderDetailDrawer from '@/components/order/OrderDetailDrawer.vue'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { ORDER_STATUS, ORDER_STATUS_TAG } from '@/utils/constants'
import { formatMoney } from '@/utils'

const compact = useMediaQuery('(max-width: 1280px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const total = ref(0)
const query = reactive({
  pageNum: 1,
  pageSize: 10,
  orderStatus: ''
})

const statusOptions = [
  { value: '', label: '全部状态' },
  ...Object.keys(ORDER_STATUS).map((key) => ({
    value: Number(key),
    label: `${key} · ${ORDER_STATUS[key]}`
  }))
]

// 按状态分页加载自己的订单。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const page = await getFarmerOrderList(
      {
        pageNum: query.pageNum,
        pageSize: query.pageSize,
        orderStatus: query.orderStatus === '' ? undefined : query.orderStatus
      },
      { silent: true }
    )
    list.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    loadError.value = '订单加载失败，请确认后端（8080）已启动'
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载订单列表。
onMounted(loadList)

// 筛选后回到第一页并重新加载。
function handleSearch() {
  query.pageNum = 1
  loadList()
}

// 重置状态筛选并重新加载。
function handleReset() {
  query.orderStatus = ''
  query.pageNum = 1
  loadList()
}

// 切换每页条数时回到第一页。
function handleSizeChange() {
  query.pageNum = 1
  loadList()
}

// ---------------- 详情 ----------------
const detailVisible = ref(false)
const detailOrder = ref(null)

// 打开订单详情抽屉。
function openDetail(order) {
  detailOrder.value = order
  detailVisible.value = true
}

// ---------------- 发货 ----------------
const shipVisible = ref(false)
const shipping = ref(false)
const shipOrder = ref(null)
const logisticsNo = ref('')

// 打开发货弹窗。
function openShip(order) {
  shipOrder.value = order
  logisticsNo.value = ''
  shipVisible.value = true
}

// 校验物流单号后发货。
async function submitShip() {
  if (!shipOrder.value) return
  const value = logisticsNo.value.trim()
  if (!value) {
    ElMessage.warning('请输入物流单号')
    return
  }
  if (value.length > 50) {
    ElMessage.warning('物流单号最长 50 个字符')
    return
  }

  shipping.value = true
  try {
    await sendOrder({ orderId: shipOrder.value.id, logisticsNo: value })
    ElMessage.success('发货成功，买家可确认收货')
    shipVisible.value = false
    loadList()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    shipping.value = false
  }
}

// ---------------- 导出 ----------------
const exporting = ref(false)

// 导出当前农户订单 Excel，并处理 JSON 错误响应与中文文件名。
async function handleExport() {
  exporting.value = true
  try {
    const response = await exportFarmerOrders()
    const contentType = response.headers['content-type'] || ''
    if (contentType.includes('application/json')) {
      let msg = '导出失败'
      try {
        msg = (JSON.parse(await response.data.text())).msg || msg
      } catch (e) {
        // 兜底文案
      }
      ElMessage.error(msg)
      return
    }

    const disposition = response.headers['content-disposition'] || ''
    const utf8Name = disposition.match(/filename\*=UTF-8''([^;]+)/i)
    const plainName = disposition.match(/filename="?([^";]+)"?/i)
    const fileName = utf8Name
      ? decodeURIComponent(utf8Name[1])
      : plainName
        ? plainName[1]
        : '农户订单.xlsx'

    const url = URL.createObjectURL(response.data)
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    // 网络错误由 request.js 统一处理
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">销售订单</h1>
        <p class="admin-page__desc">
          查看买家订单，待发货订单可填写物流单号发货；导出 Excel 按当前筛选条件生成。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ total }} 单</el-tag>
        <el-button type="primary" plain :loading="exporting" @click="handleExport">
          导出 Excel
        </el-button>
      </div>
    </header>

    <section class="admin-card">
      <div class="admin-toolbar">
        <el-select
          v-model="query.orderStatus"
          placeholder="全部状态"
          style="width: 170px"
          @change="handleSearch"
        >
          <el-option
            v-for="item in statusOptions"
            :key="String(item.value)"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <div class="admin-toolbar__right">
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </div>

      <el-alert
        v-if="loadError"
        class="admin-error"
        type="warning"
        :closable="false"
        show-icon
        :title="loadError"
      >
        <el-button size="small" @click="loadList">重新加载</el-button>
      </el-alert>

      <el-table
        v-loading="loading"
        class="admin-table"
        :data="list"
        stripe
        :empty-text="loading ? '加载中…' : '暂无订单'"
      >
        <el-table-column label="订单号" min-width="210">
          <template #default="{ row }">
            <span class="order-no">{{ row.orderNo }}</span>
          </template>
        </el-table-column>

        <el-table-column label="收货人" width="100">
          <template #default="{ row }">{{ row.receiverName }}</template>
        </el-table-column>

        <el-table-column label="金额" width="100">
          <template #default="{ row }">
            <span class="admin-price">¥{{ formatMoney(row.totalPrice) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="ORDER_STATUS_TAG[row.orderStatus]" size="small">
              {{ ORDER_STATUS[row.orderStatus] }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column v-if="!compact" prop="createTime" label="下单时间" width="170" />

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.orderStatus === 1"
              link
              type="primary"
              @click="openShip(row)"
            >
              发货
            </el-button>
            <el-button link @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="admin-pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="loadList"
          @size-change="handleSizeChange"
        />
      </div>
    </section>

    <OrderDetailDrawer v-model="detailVisible" :order="detailOrder" />

    <el-dialog v-model="shipVisible" title="订单发货" width="460px">
      <div v-if="shipOrder" class="ship-summary">
        <strong>{{ shipOrder.orderNo }}</strong>
        <p class="admin-muted">
          {{ shipOrder.receiverName }} · {{ shipOrder.receiverPhone }}
        </p>
        <p class="admin-muted">{{ shipOrder.address }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="物流单号" required>
          <el-input
            v-model="logisticsNo"
            maxlength="50"
            placeholder="例如：SF1234567890"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="submitShip">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.order-no {
  font-family: var(--farm-font-mono);
  font-size: 12.5px;
  color: #334155;
}

.ship-summary {
  padding: 12px 14px;
  margin-bottom: 16px;
  background-color: #f8fafc;
  border: 1px solid var(--farm-border);
  border-radius: 10px;
}

.ship-summary strong {
  font-family: var(--farm-font-mono);
  font-size: 13px;
  color: #0f172a;
}

.ship-summary p {
  margin-top: 4px;
}
</style>
