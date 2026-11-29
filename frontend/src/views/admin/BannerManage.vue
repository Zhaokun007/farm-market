<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addBanner,
  deleteBanner,
  getAdminBanners,
  updateBanner,
  updateBannerStatus
} from '@/api/banner'
import { getGoodsList } from '@/api/goods'
import { uploadImage } from '@/api/upload'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { resolveImageUrl } from '@/utils'

const isCompact = useMediaQuery('(max-width: 1200px)')
const isNarrow = useMediaQuery('(max-width: 1000px)')
const isMobile = useMediaQuery('(max-width: 900px)')

const loading = ref(false)
const loadError = ref('')
const list = ref([])
const goodsOptions = ref([])

const formVisible = ref(false)
const saving = ref(false)
const uploading = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  title: '',
  description: '',
  imageUrl: '',
  linkGoodsId: null,
  sort: 0,
  status: 1
})

const rules = {
  imageUrl: [{ required: true, message: '请上传轮播图片', trigger: 'change' }],
  title: [{ max: 100, message: '标题最长 100 个字符', trigger: 'blur' }],
  description: [{ max: 255, message: '副标题最长 255 个字符', trigger: 'blur' }]
}

// 加载全部轮播图，包含禁用中的记录。
async function loadBanners() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getAdminBanners({ silent: true })
    list.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '轮播图加载失败，请确认后端（8080）已启动'
    list.value = []
  } finally {
    loading.value = false
  }
}

// 加载可选关联商品，最多 100 条。
async function loadGoodsOptions() {
  try {
    const page = await getGoodsList({ pageNum: 1, pageSize: 100 }, { silent: true })
    goodsOptions.value = (page && page.records) || []
  } catch (e) {
    goodsOptions.value = []
  }
}

// 首次挂载时加载轮播图和商品选项。
onMounted(() => {
  loadBanners()
  loadGoodsOptions()
})

// 打开新增弹窗并重置表单。
function openCreate() {
  editingId.value = null
  Object.assign(form, {
    title: '',
    description: '',
    imageUrl: '',
    linkGoodsId: null,
    sort: 0,
    status: 1
  })
  formVisible.value = true
  formRef.value?.clearValidate()
}

// 打开编辑弹窗并回填当前轮播图。
function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title || '',
    description: row.description || '',
    imageUrl: row.imageUrl || '',
    linkGoodsId: row.linkGoodsId || null,
    sort: row.sort ?? 0,
    status: row.status ?? 1
  })
  formVisible.value = true
  formRef.value?.clearValidate()
}

// 上传前校验文件类型和大小（5MB）。
function beforeUpload(file) {
  if (!file.type || !file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}

// 上传图片并回填表单，成功后清除校验提示。
async function handleUpload(options) {
  uploading.value = true
  try {
    const path = await uploadImage(options.file)
    form.imageUrl = path
    formRef.value?.clearValidate('imageUrl')
    ElMessage.success('图片上传成功')
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    uploading.value = false
  }
}

// 校验表单后新增或更新轮播图。
async function save() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      title: form.title.trim() || undefined,
      description: form.description.trim() || undefined,
      imageUrl: form.imageUrl,
      linkGoodsId: form.linkGoodsId || null,
      sort: form.sort ?? 0,
      status: form.status
    }
    if (editingId.value) {
      await updateBanner(editingId.value, payload)
      ElMessage.success('轮播图已更新')
    } else {
      await addBanner(payload)
      ElMessage.success('轮播图已新增')
    }
    formVisible.value = false
    loadBanners()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    saving.value = false
  }
}

// 切换轮播图的启用或禁用状态。
async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  const action = next === 1 ? '启用' : '禁用'
  try {
    await updateBannerStatus(row.id, next)
    ElMessage.success(`已${action}`)
    loadBanners()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}

// 二次确认后删除轮播图。
async function removeBanner(row) {
  try {
    await ElMessageBox.confirm(`确定删除轮播图「${row.title || '未命名'}」吗？`, '删除轮播图', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }

  try {
    await deleteBanner(row.id)
    ElMessage.success('轮播图已删除')
    loadBanners()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">Banner 管理</h1>
        <p class="admin-page__desc">
          管理首页轮播图：上传图片、设置标题与跳转商品、排序并启用/禁用。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ list.length }} 张</el-tag>
        <el-button type="primary" @click="openCreate">新增轮播图</el-button>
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
        <el-button size="small" @click="loadBanners">重新加载</el-button>
      </el-alert>

      <el-table
        v-loading="loading"
        class="admin-table"
        :data="list"
        stripe
        :empty-text="loading ? '加载中…' : '还没有轮播图，先新增一张吧'"
      >
        <el-table-column label="图片" :width="isMobile ? 90 : isNarrow ? 120 : 180">
          <template #default="{ row }">
            <el-image
              class="banner-thumb"
              :src="resolveImageUrl(row.imageUrl)"
              :preview-src-list="[resolveImageUrl(row.imageUrl)]"
              preview-teleported
              fit="cover"
              loading="lazy"
            >
              <template #error>
                <span class="banner-thumb__placeholder">暂无图片</span>
              </template>
            </el-image>
          </template>
        </el-table-column>

        <el-table-column label="标题" :min-width="isMobile ? 140 : 180">
          <template #default="{ row }">
            <strong class="banner-title">{{ row.title || '未命名轮播' }}</strong>
            <p v-if="row.description" class="banner-desc">{{ row.description }}</p>
          </template>
        </el-table-column>

        <el-table-column v-if="!isNarrow" label="跳转商品" min-width="160">
          <template #default="{ row }">
            <span v-if="row.linkGoodsName">{{ row.linkGoodsName }}</span>
            <span v-else class="admin-muted">
              {{ row.linkGoodsId ? `商品 #${row.linkGoodsId}` : '不跳转商品' }}
            </span>
          </template>
        </el-table-column>

        <el-table-column v-if="!isNarrow" prop="sort" label="排序" width="80" />

        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column v-if="!isCompact" prop="updateTime" label="更新时间" width="170" />

        <el-table-column label="操作" :width="isMobile ? 150 : 200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button
              link
              :type="row.status === 1 ? 'warning' : 'success'"
              @click="toggleStatus(row)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="danger" @click="removeBanner(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog
      v-model="formVisible"
      :title="editingId ? '编辑轮播图' : '新增轮播图'"
      width="min(620px, 92vw)"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="轮播图片" prop="imageUrl">
          <div class="banner-edit">
            <el-image class="banner-edit__preview" :src="resolveImageUrl(form.imageUrl)" fit="cover">
              <template #error>
                <div class="banner-edit__empty">
                  <span>建议尺寸 1200×420</span>
                  <small>支持 jpg/png/webp，最大 5MB</small>
                </div>
              </template>
            </el-image>
            <div class="banner-edit__upload">
              <el-upload
                :show-file-list="false"
                accept="image/*"
                :before-upload="beforeUpload"
                :http-request="handleUpload"
              >
                <el-button :loading="uploading" type="primary" plain>
                  {{ form.imageUrl ? '重新上传' : '上传图片' }}
                </el-button>
              </el-upload>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="标题" prop="title">
          <el-input
            v-model="form.title"
            maxlength="100"
            placeholder="例如：当季鲜果 · 产地直发"
          />
        </el-form-item>

        <el-form-item label="副标题/推荐文案" prop="description">
          <el-input
            v-model="form.description"
            maxlength="255"
            show-word-limit
            placeholder="例如：产地直发 · 农户直达 · 今日现摘"
          />
        </el-form-item>

        <el-form-item label="跳转商品">
          <el-select
            v-model="form.linkGoodsId"
            clearable
            filterable
            placeholder="不跳转商品（点击滚动到商品区）"
            style="width: 100%"
          >
            <el-option
              v-for="item in goodsOptions"
              :key="item.id"
              :label="`${item.goodsName}（¥${item.price}/${item.unit}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <div class="banner-edit__row">
          <el-form-item label="排序（越小越靠前）">
            <el-input-number v-model="form.sort" :min="0" :max="9999" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch
              v-model="form.status"
              :active-value="1"
              :inactive-value="0"
              active-text="启用"
              inactive-text="禁用"
            />
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">
          {{ editingId ? '保存修改' : '新增轮播图' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.banner-thumb {
  width: 160px;
  height: 56px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 8px;
}

.banner-thumb__placeholder {
  display: grid;
  place-items: center;
  width: 160px;
  height: 56px;
  font-size: 11px;
  color: #047857;
}

.banner-title {
  font-size: 13px;
  color: #0f172a;
}

.banner-desc {
  margin-top: 2px;
  font-size: 11.5px;
  color: #94a3b8;
}

.banner-edit {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  align-items: flex-end;
}

.banner-edit__preview {
  width: 320px;
  height: 112px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 10px;
}

.banner-edit__empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 320px;
  height: 112px;
  color: #047857;
}

.banner-edit__empty span {
  font-size: 12px;
  font-weight: 600;
}

.banner-edit__empty small {
  margin-top: 4px;
  font-size: 11px;
  color: #6b7280;
}

.banner-edit__row {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
}
</style>
