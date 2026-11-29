<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { exportAdminOrders, getAdminOrderList, getOrderDetail } from '@/api/order'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { ORDER_STATUS, ORDER_STATUS_TAG } from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

const compact = useMediaQuery('(max-width: 1200px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const total = ref(0)
const query = reactive({
  pageNum: 1,
  pageSize: 10,
  orderStatus: '',
  orderNo: ''
})

const statusOptions = [
  { value: '', label: '全部状态' },
  ...Object.keys(ORDER_STATUS).map((key) => ({
    value: Number(key),
    label: `${key} · ${ORDER_STATUS[key]}`
  }))
]

// 按状态和订单号分页加载全站订单。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const page = await getAdminOrderList(
      {
        pageNum: query.pageNum,
        pageSize: query.pageSize,
        orderStatus: query.orderStatus === '' ? undefined : query.orderStatus,
        orderNo: query.orderNo.trim() || undefined
      },
      { silent: true }
    )
    list.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    loadError.value = '订单列表加载失败，请确认后端（8080）已启动'
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载订单列表。
onMounted(loadList)

// 搜索时回到第一页并重新加载。
function handleSearch() {
  query.pageNum = 1
  loadList()
}

// 重置筛选条件并重新加载。
function handleReset() {
  query.orderStatus = ''
  query.orderNo = ''
  query.pageNum = 1
  loadList()
}

// 切换每页条数时回到第一页。
function handleSizeChange() {
  query.pageNum = 1
  loadList()
}

// ---------------- 订单详情 ----------------
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref(null)

// 加载并打开订单详情抽屉。
async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  detailError.value = ''
  detail.value = null
  try {
    detail.value = await getOrderDetail(row.id, { silent: true })
  } catch (e) {
    detailError.value = '订单详情加载失败，请稍后重试'
  } finally {
    detailLoading.value = false
  }
}

// ---------------- 导出 Excel ----------------
const exporting = ref(false)

// 按当前筛选条件导出订单 Excel，并处理 JSON 错误响应与中文文件名。
async function handleExport() {
  exporting.value = true
  try {
    const response = await exportAdminOrders({
      orderStatus: query.orderStatus === '' ? undefined : query.orderStatus,
      orderNo: query.orderNo.trim() || undefined
    })

    const contentType = response.headers['content-type'] || ''
    // 401/403/400/500 时后端返回的是 JSON（HTTP 200），需要按 Content-Type 区分
    if (contentType.includes('application/json')) {
      let msg = '导出失败'
      try {
        const body = JSON.parse(await response.data.text())
        msg = body.msg || msg
      } catch (e) {
        // 忽略解析失败，用兜底文案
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
        : '订单列表.xlsx'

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
    // 网络错误等由 request.js 统一提示
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">农户订单</h1>
        <p class="admin-page__desc">
          查看全平台订单，按状态或订单号筛选；导出 Excel 会按当前筛选条件生成。
        </p>
      </div>
      <div class="admin-page__actions">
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

        <el-input
          v-model="query.orderNo"
          placeholder="订单号"
          clearable
          style="width: 260px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />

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
        :empty-text="loading ? '加载中…' : '没有符合条件的订单'"
      >
        <el-table-column label="订单号" min-width="210">
          <template #default="{ row }">
            <span class="order-no">{{ row.orderNo }}</span>
          </template>
        </el-table-column>

        <el-table-column v-if="!compact" label="收货人" width="110">
          <template #default="{ row }">{{ row.receiverName }}</template>
        </el-table-column>

        <el-table-column v-if="!compact" label="农户" width="110">
          <template #default="{ row }">{{ row.farmerName }}</template>
        </el-table-column>

        <el-table-column label="金额" width="110">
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

        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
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

    <el-drawer v-model="detailVisible" title="订单详情" size="560px">
      <div v-loading="detailLoading" class="order-detail">
        <el-alert
          v-if="detailError"
          type="warning"
          :closable="false"
          show-icon
          :title="detailError"
        />

        <template v-else-if="detail">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="订单号" :span="2">
              <span class="order-no">{{ detail.orderNo }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="ORDER_STATUS_TAG[detail.orderStatus]" size="small">
                {{ ORDER_STATUS[detail.orderStatus] }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="金额">
              ¥{{ formatMoney(detail.totalPrice) }}
            </el-descriptions-item>
            <el-descriptions-item label="农户">{{ detail.farmerName }}</el-descriptions-item>
            <el-descriptions-item label="物流单号">
              {{ detail.logisticsNo || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="收货人">{{ detail.receiverName }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">
              {{ detail.receiverPhone }}
            </el-descriptions-item>
            <el-descriptions-item label="收货地址" :span="2">
              {{ detail.address }}
            </el-descriptions-item>
            <el-descriptions-item label="备注" :span="2">
              {{ detail.remark || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="下单时间">
              {{ detail.createTime || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="付款时间">
              {{ detail.payTime || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="发货时间">
              {{ detail.sendTime || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="完成时间">
              {{ detail.finishTime || '—' }}
            </el-descriptions-item>
          </el-descriptions>

          <div class="order-detail__items">
            <h4>商品明细</h4>
            <el-table :data="detail.items || []" size="small" border>
              <el-table-column label="商品" min-width="190">
                <template #default="{ row }">
                  <div class="admin-goods-cell">
                    <span class="admin-goods-cell__image">
                      <el-image
                        :src="resolveImageUrl(row.goodsImage)"
                        :alt="row.goodsName"
                        fit="cover"
                        style="width: 40px; height: 40px"
                      >
                        <template #error>
                          <span class="admin-goods-cell__placeholder">
                            {{ row.goodsName.slice(0, 1) }}
                          </span>
                        </template>
                      </el-image>
                    </span>
                    <span class="admin-goods-cell__text">
                      <span class="admin-goods-cell__name">{{ row.goodsName }}</span>
                      <span class="admin-goods-cell__meta">{{ row.origin || '产地未填' }}</span>
                    </span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="单价" width="90">
                <template #default="{ row }">¥{{ formatMoney(row.singlePrice) }}</template>
              </el-table-column>
              <el-table-column prop="num" label="数量" width="70" />
              <el-table-column label="小计" width="100">
                <template #default="{ row }">
                  ¥{{ formatMoney(Number(row.singlePrice) * Number(row.num)) }}
                </template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped lang="scss">
.order-no {
  font-family: var(--farm-font-mono);
  font-size: 12.5px;
  color: #334155;
}

.order-detail__items {
  margin-top: 20px;
}

.order-detail__items h4 {
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}
</style>
