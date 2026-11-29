<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getAdminAfterSales,
  getFarmerAfterSales,
  handleAfterSale
} from '@/api/afterSale'
import { useMediaQuery } from '@/composables/useMediaQuery'
import {
  AFTER_SALE_STATUS,
  AFTER_SALE_STATUS_TAG,
  AFTER_SALE_TYPES
} from '@/utils/constants'

const props = defineProps({
  role: {
    type: String,
    required: true,
    validator: (value) => ['farmer', 'admin'].includes(value)
  }
})

const compact = useMediaQuery('(max-width: 1280px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const status = ref('')

const statusOptions = [
  { value: '', label: '全部状态' },
  { value: 0, label: '待处理' },
  { value: 1, label: '已处理' },
  { value: 2, label: '已拒绝' }
]

const pendingCount = computed(
  () => list.value.filter((item) => item.status === 0).length
)

// 按角色和状态加载售后列表，失败时展示重试提示。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const params = { status: status.value === '' ? undefined : status.value }
    const data =
      props.role === 'admin'
        ? await getAdminAfterSales(params, { silent: true })
        : await getFarmerAfterSales(params, { silent: true })
    list.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '售后申请加载失败，请确认后端（8080）已启动'
    list.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载售后列表。
onMounted(loadList)

// ---------------- 处理 ----------------
const handleVisible = ref(false)
const handling = ref(false)
const current = ref(null)
const handleForm = reactive({
  status: 1,
  handleRemark: ''
})

// 打开处理弹窗并重置处理表单。
function openHandle(row) {
  current.value = row
  handleForm.status = 1
  handleForm.handleRemark = ''
  handleVisible.value = true
}

// 提交售后处理结果，拒绝时必须填写处理说明。
async function submitHandle() {
  if (!current.value) return
  const remark = handleForm.handleRemark.trim()
  if (handleForm.status === 2 && !remark) {
    ElMessage.warning('拒绝售后时请填写处理说明')
    return
  }

  handling.value = true
  try {
    await handleAfterSale({
      afterSaleId: current.value.id,
      status: handleForm.status,
      handleRemark: remark || undefined
    })
    ElMessage.success(handleForm.status === 1 ? '已通过售后申请' : '已拒绝售后申请')
    handleVisible.value = false
    loadList()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    handling.value = false
  }
}
</script>

<template>
  <section class="admin-card">
    <div class="admin-toolbar">
      <el-select
        v-model="status"
        placeholder="全部状态"
        style="width: 140px"
        @change="loadList"
      >
        <el-option
          v-for="item in statusOptions"
          :key="String(item.value)"
          :label="item.label"
          :value="item.value"
        />
      </el-select>

      <div class="admin-toolbar__right">
        <el-tag type="success" effect="plain" round>
          共 {{ list.length }} 条 · 待处理 {{ pendingCount }}
        </el-tag>
        <el-button @click="loadList">刷新</el-button>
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
      :empty-text="loading ? '加载中…' : '暂无售后申请'"
    >
      <el-table-column prop="orderNo" label="订单号" min-width="200">
        <template #default="{ row }">
          <span class="order-no">{{ row.orderNo }}</span>
        </template>
      </el-table-column>

      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          {{ AFTER_SALE_TYPES[row.type] || row.type }}
        </template>
      </el-table-column>

      <el-table-column
        prop="reason"
        label="售后原因"
        min-width="220"
        show-overflow-tooltip
      />

      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="AFTER_SALE_STATUS_TAG[row.status]" size="small">
            {{ AFTER_SALE_STATUS[row.status] }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column v-if="!compact" prop="createTime" label="申请时间" width="170" />

      <el-table-column
        prop="handleRemark"
        label="处理说明"
        min-width="180"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          <span :class="{ 'admin-muted': !row.handleRemark }">
            {{ row.handleRemark || '—' }}
          </span>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 0"
            link
            type="primary"
            @click="openHandle(row)"
          >
            处理
          </el-button>
          <span v-else class="admin-muted">已完成</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="handleVisible" title="处理售后" width="500px">
      <div v-if="current" class="after-sale-summary">
        <strong>{{ current.orderNo }}</strong>
        <p class="admin-muted">
          类型：{{ AFTER_SALE_TYPES[current.type] || current.type }}
        </p>
        <p>原因：{{ current.reason }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="处理结果" required>
          <el-radio-group v-model="handleForm.status">
            <el-radio :label="1">通过</el-radio>
            <el-radio :label="2">拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理说明">
          <el-input
            v-model="handleForm.handleRemark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            :placeholder="
              handleForm.status === 2
                ? '拒绝时必填，例如：商品已签收超过 7 天，不符合退货条件'
                : '选填，例如：已联系买家协商补偿'
            "
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="handling" @click="submitHandle">
          确认处理
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped lang="scss">
.order-no {
  font-family: var(--farm-font-mono);
  font-size: 12.5px;
  color: #334155;
}

.after-sale-summary {
  padding: 12px 14px;
  margin-bottom: 16px;
  font-size: 12.5px;
  line-height: 1.8;
  color: #475569;
  background-color: #f8fafc;
  border-radius: 8px;
}

.after-sale-summary strong {
  font-family: var(--farm-font-mono);
  font-size: 13px;
  color: #0f172a;
}
</style>
