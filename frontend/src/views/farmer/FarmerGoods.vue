<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteGoods, getMyGoodsList, updateGoodsSale } from '@/api/goods'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { AUDIT_STATUS, AUDIT_STATUS_TAG } from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

const router = useRouter()
const compact = useMediaQuery('(max-width: 1280px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const total = ref(0)
const query = reactive({
  pageNum: 1,
  pageSize: 10,
  auditStatus: '',
  keyword: ''
})

const auditOptions = [
  { value: '', label: '全部状态' },
  { value: 0, label: '待审核' },
  { value: 1, label: '审核通过' },
  { value: 2, label: '审核拒绝' }
]

// 按审核状态和关键字分页加载自己的商品。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const page = await getMyGoodsList(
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
    loadError.value = '商品加载失败，请确认后端（8080）已启动'
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载商品列表。
onMounted(loadList)

// 搜索时回到第一页并重新加载。
function handleSearch() {
  query.pageNum = 1
  loadList()
}

// 重置筛选条件并重新加载。
function handleReset() {
  query.auditStatus = ''
  query.keyword = ''
  query.pageNum = 1
  loadList()
}

// 切换每页条数时回到第一页。
function handleSizeChange() {
  query.pageNum = 1
  loadList()
}

// 跳转到商品编辑页。
function openEdit(row) {
  router.push({ name: 'FarmerGoodsEdit', params: { id: row.id } })
}

// 二次确认后上架或下架商品。
async function toggleSale(row) {
  const next = row.isSale === 1 ? 0 : 1
  const action = next === 1 ? '上架' : '下架'
  try {
    await ElMessageBox.confirm(`确定要${action}「${row.goodsName}」吗？`, '提示', {
      type: 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }

  try {
    await updateGoodsSale(row.id, next)
    ElMessage.success(`${action}成功`)
    loadList()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}

// 二次确认后删除商品。
async function removeGoods(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除商品「${row.goodsName}」吗？删除后前台不再展示。`,
      '删除商品',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }

  try {
    await deleteGoods(row.id)
    ElMessage.success('商品已删除')
    loadList()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">我的商品</h1>
        <p class="admin-page__desc">
          发布、编辑、上下架自己的农产品；编辑商品后会重新进入待审核，通过前前台不可见。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ total }} 件</el-tag>
        <el-button type="primary" @click="router.push({ name: 'FarmerGoodsCreate' })">
          发布商品
        </el-button>
      </div>
    </header>

    <section class="admin-card">
      <div class="admin-toolbar">
        <el-select v-model="query.auditStatus" placeholder="全部状态" style="width: 140px" @change="handleSearch">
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
        :empty-text="loading ? '加载中…' : '还没有发布商品'"
      >
        <el-table-column label="商品" min-width="220">
          <template #default="{ row }">
            <div class="admin-goods-cell">
              <span class="admin-goods-cell__image">
                <el-image
                  :src="resolveImageUrl(row.imageUrl)"
                  :alt="row.goodsName"
                  fit="cover"
                  style="width: 48px; height: 48px"
                >
                  <template #error>
                    <span class="admin-goods-cell__placeholder">
                      {{ row.goodsName?.slice(0, 1) || '?' }}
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

        <el-table-column label="价格" width="100">
          <template #default="{ row }">
            <span class="admin-price">¥{{ formatMoney(row.price) }}</span>
            <span class="admin-muted">/{{ row.unit }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="stock" label="库存" width="70" />
        <el-table-column v-if="!compact" prop="sales" label="销量" width="70" />

        <el-table-column label="审核" width="100">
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

        <el-table-column label="上架" width="80">
          <template #default="{ row }">
            <el-tag :type="row.isSale === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.isSale === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column v-if="!compact" prop="updateTime" label="更新时间" width="170" />

        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button
              link
              :type="row.isSale === 1 ? 'warning' : 'success'"
              @click="toggleSale(row)"
            >
              {{ row.isSale === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button link type="danger" @click="removeGoods(row)">删除</el-button>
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
  </div>
</template>
