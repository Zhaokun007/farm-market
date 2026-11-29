<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auditGoods, getAdminGoodsList } from '@/api/goods'
import GoodsDetailDrawer from '@/components/admin/GoodsDetailDrawer.vue'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { AUDIT_STATUS, AUDIT_STATUS_TAG } from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

// 窄屏隐藏库存、提交时间等次要列，避免表格横向溢出
const compact = useMediaQuery('(max-width: 1280px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const total = ref(0)
const query = reactive({
  pageNum: 1,
  pageSize: 10,
  auditStatus: 0,
  keyword: ''
})

const auditOptions = [
  { value: 0, label: '待审核' },
  { value: 1, label: '审核通过' },
  { value: 2, label: '审核拒绝' },
  { value: '', label: '全部状态' }
]

// 按审核状态和关键字分页加载商品。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const page = await getAdminGoodsList(
      {
        pageNum: query.pageNum,
        pageSize: query.pageSize,
        auditStatus: query.auditStatus === '' ? undefined : query.auditStatus,
        keyword: query.keyword.trim() || undefined
      },
      { silent: true }
    )
    list.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    loadError.value = '商品列表加载失败，请确认后端（8080）已启动'
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载待审核商品。
onMounted(loadList)

// 搜索时回到第一页并重新加载。
function handleSearch() {
  query.pageNum = 1
  loadList()
}

// 重置为待审核筛选并重新加载。
function handleReset() {
  query.auditStatus = 0
  query.keyword = ''
  query.pageNum = 1
  loadList()
}

// 切换每页条数时回到第一页。
function handleSizeChange() {
  query.pageNum = 1
  loadList()
}

// ---------------- 详情抽屉 ----------------
const detailVisible = ref(false)
const currentGoods = ref(null)

// 打开商品详情抽屉。
function openDetail(row) {
  currentGoods.value = row
  detailVisible.value = true
}

// ---------------- 审核弹窗 ----------------
const auditVisible = ref(false)
const auditLoading = ref(false)
const auditRow = ref(null)
const auditForm = reactive({
  auditStatus: 1,
  rejectReason: ''
})

// 打开审核弹窗并重置审核表单。
function openAudit(row) {
  auditRow.value = row
  auditForm.auditStatus = 1
  auditForm.rejectReason = ''
  auditVisible.value = true
}

// 提交审核结果，驳回时必须填写原因。
async function submitAudit() {
  if (!auditRow.value) return
  if (auditForm.auditStatus === 2 && !auditForm.rejectReason.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }

  auditLoading.value = true
  try {
    await auditGoods({
      goodsId: auditRow.value.id,
      auditStatus: auditForm.auditStatus,
      rejectReason: auditForm.auditStatus === 2 ? auditForm.rejectReason.trim() : undefined
    })
    ElMessage.success(auditForm.auditStatus === 1 ? '已审核通过' : '已驳回')
    auditVisible.value = false
    loadList()
  } catch (e) {
    // 失败提示由 request.js 统一处理
  } finally {
    auditLoading.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">商品审核</h1>
        <p class="admin-page__desc">
          审核农户发布的商品；通过后才会出现在前台列表，驳回需填写原因并展示给农户。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ total }} 件</el-tag>
      </div>
    </header>

    <section class="admin-card">
      <div class="admin-toolbar">
        <el-select
          v-model="query.auditStatus"
          style="width: 140px"
          @change="handleSearch"
        >
          <el-option
            v-for="item in auditOptions"
            :key="String(item.value)"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-input
          v-model="query.keyword"
          placeholder="商品名称关键字"
          clearable
          style="width: 220px"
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
        :empty-text="loading ? '加载中…' : '没有符合条件的商品'"
      >
        <el-table-column label="商品" min-width="210">
          <template #default="{ row }">
            <div class="admin-goods-cell">
              <span class="admin-goods-cell__image">
                <el-image
                  :src="resolveImageUrl(row.imageUrl)"
                  :alt="row.goodsName"
                  fit="cover"
                  style="width: 44px; height: 44px"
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
                <span class="admin-goods-cell__meta">
                  {{ row.categoryName }} · {{ row.origin || '产地未填' }}
                </span>
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="农户" width="100">
          <template #default="{ row }">{{ row.farmerName }}</template>
        </el-table-column>

        <el-table-column label="价格" width="100">
          <template #default="{ row }">
            <span class="admin-price">¥{{ formatMoney(row.price) }}</span>
            <span class="admin-muted">/{{ row.unit }}</span>
          </template>
        </el-table-column>

        <el-table-column v-if="!compact" prop="stock" label="库存" width="70" />

        <el-table-column label="审核状态" width="100">
          <template #default="{ row }">
            <el-tooltip
              :disabled="!row.rejectReason"
              :content="row.rejectReason || ''"
              placement="top"
            >
              <el-tag :type="AUDIT_STATUS_TAG[row.auditStatus]" size="small">
                {{ AUDIT_STATUS[row.auditStatus] }}
              </el-tag>
            </el-tooltip>
          </template>
        </el-table-column>

        <el-table-column v-if="!compact" prop="createTime" label="提交时间" width="170" />

        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.auditStatus === 0"
              link
              type="primary"
              @click="openAudit(row)"
            >
              审核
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

    <GoodsDetailDrawer v-model="detailVisible" :goods="currentGoods" />

    <el-dialog v-model="auditVisible" title="商品审核" width="520px">
      <div v-if="auditRow" class="audit-summary">
        <div class="audit-summary__main">
          <strong>{{ auditRow.goodsName }}</strong>
          <p class="admin-muted">
            {{ auditRow.categoryName }} · {{ auditRow.farmerName }} ·
            {{ auditRow.origin || '产地未填' }}
          </p>
        </div>
        <div class="audit-summary__price">
          ¥{{ formatMoney(auditRow.price) }}<small>/{{ auditRow.unit }}</small>
        </div>
      </div>

      <el-form label-position="top">
        <el-form-item label="审核结果">
          <el-radio-group v-model="auditForm.auditStatus">
            <el-radio :value="1">通过</el-radio>
            <el-radio :value="2">驳回</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item v-if="auditForm.auditStatus === 2" label="驳回原因" required>
          <el-input
            v-model="auditForm.rejectReason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请填写驳回原因，农户会在自己的商品里看到"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditLoading" @click="submitAudit">
          确认审核
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.audit-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 20px;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  margin-bottom: 16px;
  background-color: #f8fafc;
  border: 1px solid var(--farm-border);
  border-radius: 10px;
}

.audit-summary__main strong {
  font-size: 15px;
  color: #0f172a;
}

.audit-summary__price {
  font-size: 18px;
  font-weight: 700;
  color: #dc2626;
  white-space: nowrap;
}

.audit-summary__price small {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}
</style>
