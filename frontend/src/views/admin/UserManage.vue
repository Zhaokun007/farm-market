<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminUserList, updateUserStatus } from '@/api/user'
import { useUserStore } from '@/store/user'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { roleLabel } from '@/utils/constants'

const userStore = useUserStore()
// 窄屏隐藏手机号、最近登录、注册时间，保证表格不横向溢出
const compact = useMediaQuery('(max-width: 1280px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const total = ref(0)
const query = reactive({
  pageNum: 1,
  pageSize: 10,
  role: '',
  keyword: ''
})

const roleOptions = [
  { value: '', label: '全部角色' },
  { value: 'buyer', label: '买家' },
  { value: 'farmer', label: '农户' },
  { value: 'admin', label: '管理员' }
]

// 返回角色对应的标签颜色。
function roleTagType(role) {
  return { buyer: 'info', farmer: 'success', admin: 'warning' }[role] || 'info'
}

// 按角色和关键字分页加载用户。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const page = await getAdminUserList(
      {
        pageNum: query.pageNum,
        pageSize: query.pageSize,
        role: query.role || undefined,
        keyword: query.keyword.trim() || undefined
      },
      { silent: true }
    )
    list.value = (page && page.records) || []
    total.value = (page && page.total) || 0
  } catch (e) {
    loadError.value = '用户列表加载失败，请确认后端（8080）已启动'
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载用户列表。
onMounted(loadList)

// 搜索时回到第一页并重新加载。
function handleSearch() {
  query.pageNum = 1
  loadList()
}

// 重置筛选条件并重新加载。
function handleReset() {
  query.role = ''
  query.keyword = ''
  query.pageNum = 1
  loadList()
}

// 切换每页条数时回到第一页。
function handleSizeChange() {
  query.pageNum = 1
  loadList()
}

// 管理员不能封禁自己或其他管理员。
function canOperate(row) {
  return row.role !== 'admin' && row.id !== userStore.userInfo?.id
}

const statusLoading = ref(null)

// 二次确认后封禁或解封用户。
async function toggleStatus(row) {
  const nextStatus = row.status === 1 ? 0 : 1
  const action = nextStatus === 0 ? '封禁' : '解封'
  const tip =
    nextStatus === 0
      ? '封禁后该用户会被立即拦截，携带旧 token 访问也会失败。'
      : '解封后该用户可以正常登录和使用平台。'
  try {
    await ElMessageBox.confirm(`确定要${action}用户「${row.username}」吗？${tip}`, '提示', {
      type: 'warning',
      confirmButtonText: `确认${action}`,
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }

  statusLoading.value = row.id
  try {
    await updateUserStatus(row.id, nextStatus)
    ElMessage.success(`${action}成功`)
    loadList()
  } catch (e) {
    // 失败提示由 request.js 统一处理
  } finally {
    statusLoading.value = null
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">用户管理</h1>
        <p class="admin-page__desc">
          查看平台注册用户，按角色和关键字筛选，封禁或解封违规账号；管理员账号与当前登录账号不可操作。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ total }} 个用户</el-tag>
      </div>
    </header>

    <section class="admin-card">
      <div class="admin-toolbar">
        <el-select
          v-model="query.role"
          placeholder="全部角色"
          style="width: 140px"
          @change="handleSearch"
        >
          <el-option
            v-for="item in roleOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-input
          v-model="query.keyword"
          placeholder="账号 / 昵称 / 手机号"
          clearable
          style="width: 240px"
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
        :empty-text="loading ? '加载中…' : '没有符合条件的用户'"
      >
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="账号" min-width="150">
          <template #default="{ row }">
            <strong>{{ row.username }}</strong>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="昵称" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.name || '—' }}</template>
        </el-table-column>
        <el-table-column v-if="!compact" label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="90">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.role)" effect="plain" size="small">
              {{ roleLabel(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常' : '已封禁' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="!compact" prop="lastLoginTime" label="最近登录" width="170">
          <template #default="{ row }">{{ row.lastLoginTime || '—' }}</template>
        </el-table-column>
        <el-table-column v-if="!compact" prop="createTime" label="注册时间" width="170" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="canOperate(row)"
              link
              :type="row.status === 1 ? 'danger' : 'success'"
              :loading="statusLoading === row.id"
              @click="toggleStatus(row)"
            >
              {{ row.status === 1 ? '封禁' : '解封' }}
            </el-button>
            <el-tooltip v-else content="管理员账号或当前登录账号不可操作" placement="top">
              <span class="admin-muted">—</span>
            </el-tooltip>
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
