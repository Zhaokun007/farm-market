<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getAdminGoodsList } from '@/api/goods'
import GoodsDetailDrawer from '@/components/admin/GoodsDetailDrawer.vue'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { AUDIT_STATUS, AUDIT_STATUS_TAG } from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

// 窄屏隐藏库存、销量、提交时间，保证表格不横向溢出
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

const detailVisible = ref(false)
const currentGoods = ref(null)

// 打开商品详情抽屉。
function openDetail(row) {
  currentGoods.value = row
  detailVisible.value = true
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">农户商品</h1>
        <p class="admin-page__desc">
          管理员视角查看全部农户商品，排查上下架、审核状态与库存情况（本页只读）。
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
          placeholder="全部状态"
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
        <el-table-column v-if="!compact" prop="sales" label="销量" width="70" />

        <el-table-column label="上架" width="70">
          <template #default="{ row }">
            <el-tag :type="row.isSale === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.isSale === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="审核" width="90">
          <template #default="{ row }">
            <el-tag :type="AUDIT_STATUS_TAG[row.auditStatus]" size="small">
              {{ AUDIT_STATUS[row.auditStatus] }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column v-if="!compact" prop="createTime" label="提交时间" width="170" />

        <el-table-column label="操作" width="80" fixed="right">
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

    <GoodsDetailDrawer v-model="detailVisible" :goods="currentGoods" />
  </div>
</template>
