<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addCategory,
  deleteCategory,
  getAdminCategoryList,
  updateCategory
} from '@/api/category'
import { useMediaQuery } from '@/composables/useMediaQuery'

const compact = useMediaQuery('(max-width: 1280px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])

// 加载分类列表，包含每个分类下的商品数量。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getAdminCategoryList({ silent: true })
    list.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '分类列表加载失败，请确认后端（8080）已启动'
    list.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载分类列表。
onMounted(loadList)

// ---------------- 新增 / 编辑 ----------------
const dialogVisible = ref(false)
const dialogMode = ref('add')
const saving = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  categoryName: '',
  sort: 0
})
const rules = {
  categoryName: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { max: 50, message: '分类名称最长 50 个字符', trigger: 'blur' }
  ]
}

// 打开新增弹窗，sort 默认取当前最大值加一。
function openAdd() {
  dialogMode.value = 'add'
  form.id = null
  form.categoryName = ''
  form.sort = list.value.length ? Math.max(...list.value.map((item) => item.sort || 0)) + 1 : 1
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

// 打开编辑弹窗并回填分类信息。
function openEdit(row) {
  dialogMode.value = 'edit'
  form.id = row.id
  form.categoryName = row.categoryName
  form.sort = row.sort ?? 0
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

// 校验后新增或更新分类。
async function submitForm() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      categoryName: form.categoryName.trim(),
      sort: Number(form.sort) || 0
    }
    if (dialogMode.value === 'add') {
      await addCategory(payload)
      ElMessage.success('分类已新增')
    } else {
      await updateCategory(form.id, payload)
      ElMessage.success('分类已更新')
    }
    dialogVisible.value = false
    loadList()
  } catch (e) {
    // 失败提示由 request.js 统一处理（重名等具体原因直接展示后端 msg）
  } finally {
    saving.value = false
  }
}

// 二次确认后删除分类，分类下仍有商品时后端会拒绝。
async function removeCategory(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除分类「${row.categoryName}」吗？分类下仍有商品时后端会拒绝删除。`,
      '提示',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }

  try {
    await deleteCategory(row.id)
    ElMessage.success('分类已删除')
    loadList()
  } catch (e) {
    // 失败提示由 request.js 统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">分类管理</h1>
        <p class="admin-page__desc">
          维护前台展示的农产品分类；分类重名或仍有商品引用时不允许保存/删除。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-button type="primary" @click="openAdd">新增分类</el-button>
      </div>
    </header>

    <section class="admin-card">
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
        :empty-text="loading ? '加载中…' : '暂无分类'"
      >
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="分类名称" min-width="180">
          <template #default="{ row }">
            <strong>{{ row.categoryName }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="商品数" width="100">
          <template #default="{ row }">
            <el-tag type="info" effect="plain" size="small">
              {{ row.goodsCount ?? 0 }} 件
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="!compact" prop="createTime" label="创建时间" width="180" />
        <el-table-column v-if="!compact" prop="updateTime" label="更新时间" width="180" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="removeCategory(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新增分类' : '编辑分类'"
      width="420px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="分类名称" prop="categoryName">
          <el-input
            v-model="form.categoryName"
            maxlength="50"
            show-word-limit
            placeholder="例如：果蔬"
          />
        </el-form-item>
        <el-form-item label="排序号" prop="sort">
          <el-input-number
            v-model="form.sort"
            :min="0"
            :max="9999"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
