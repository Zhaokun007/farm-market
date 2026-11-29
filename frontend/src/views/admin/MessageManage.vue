<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminMessageList, hideMessage } from '@/api/message'
import { useMediaQuery } from '@/composables/useMediaQuery'

const isCompact = useMediaQuery('(max-width: 1200px)')
const isNarrow = useMediaQuery('(max-width: 1000px)')
const isMobile = useMediaQuery('(max-width: 900px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const keyword = ref('')
const hidingId = ref(null)

// 按关键字加载全部留言。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getAdminMessageList(
      { keyword: keyword.value.trim() || undefined },
      { silent: true }
    )
    list.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '留言加载失败，请确认后端（8080）已启动'
    list.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载留言列表。
onMounted(loadList)

// 按关键字搜索留言。
function handleSearch() {
  loadList()
}

// 清空关键字并重新加载。
function handleReset() {
  keyword.value = ''
  loadList()
}

// 二次确认后隐藏违规留言。
async function hide(row) {
  try {
    await ElMessageBox.confirm(
      `确定隐藏「${row.userName || '买家'}」在「${row.goodsName}」下的这条留言吗？隐藏后公开列表不再展示。`,
      '隐藏留言',
      { type: 'warning', confirmButtonText: '隐藏', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }

  hidingId.value = row.id
  try {
    await hideMessage(row.id)
    ElMessage.success('留言已隐藏')
    loadList()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    hidingId.value = null
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">留言管理</h1>
        <p class="admin-page__desc">
          查看全平台商品留言与农户回复，对违规或无效留言做隐藏处理；隐藏不物理删除，买卖双方仍可追溯。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ list.length }} 条</el-tag>
      </div>
    </header>

    <section class="admin-card">
      <div class="admin-toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索留言内容"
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
        :empty-text="loading ? '加载中…' : '暂无留言'"
      >
        <el-table-column
          prop="goodsName"
          label="商品"
          :min-width="isMobile ? 120 : 150"
          show-overflow-tooltip
        />

        <el-table-column
          v-if="!isNarrow"
          prop="userName"
          label="留言人"
          width="120"
          show-overflow-tooltip
        />

        <el-table-column
          prop="content"
          label="留言内容"
          :min-width="isMobile ? 160 : 240"
          show-overflow-tooltip
        />

        <el-table-column v-if="!isNarrow" label="农户回复" min-width="220">
          <template #default="{ row }">
            <span :class="{ 'admin-muted': !row.replyContent }">
              {{ row.replyContent || '未回复' }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'info' : 'success'" size="small" effect="plain">
              {{ row.status === 1 ? '已隐藏' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column v-if="!isCompact" prop="createTime" label="留言时间" width="170" />

        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0"
              link
              type="danger"
              :loading="hidingId === row.id"
              @click="hide(row)"
            >
              隐藏
            </el-button>
            <span v-else class="admin-muted">已隐藏</span>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>
