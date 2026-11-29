<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addGoods, getMyGoodsDetail, updateGoods } from '@/api/goods'
import { getCategoryList } from '@/api/category'
import { uploadImage } from '@/api/upload'
import { GOODS_UNITS } from '@/utils/constants'
import { resolveImageUrl } from '@/utils'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => Boolean(route.params.id))
const goodsId = computed(() => Number(route.params.id))

const formRef = ref()
const categories = ref([])
const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const uploading = ref(false)

const form = reactive({
  categoryId: null,
  goodsName: '',
  price: 0.01,
  unit: '斤',
  stock: 1,
  origin: '',
  plantTime: null,
  traceInfo: '',
  intro: '',
  imageUrl: ''
})

const rules = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  goodsName: [
    { required: true, message: '请输入商品名称', trigger: 'blur' },
    { max: 100, message: '商品名称最长 100 个字符', trigger: 'blur' }
  ],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }],
  unit: [{ required: true, message: '请选择单位', trigger: 'change' }],
  stock: [{ required: true, message: '请输入库存', trigger: 'blur' }],
  imageUrl: [{ required: true, message: '请上传商品主图', trigger: 'change' }]
}

// 加载分类下拉选项。
async function loadCategories() {
  try {
    const data = await getCategoryList({ silent: true })
    categories.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '分类加载失败，请确认后端已启动'
  }
}

// 编辑模式下加载商品详情并回填表单。
async function loadGoods() {
  if (!isEdit.value) return
  loading.value = true
  loadError.value = ''
  try {
    const data = await getMyGoodsDetail(goodsId.value, { silent: true })
    Object.assign(form, {
      categoryId: data.categoryId,
      goodsName: data.goodsName || '',
      price: Number(data.price || 0.01),
      unit: data.unit || '斤',
      stock: data.stock ?? 0,
      origin: data.origin || '',
      plantTime: data.plantTime || null,
      traceInfo: data.traceInfo || '',
      intro: data.intro || '',
      imageUrl: data.imageUrl || ''
    })
  } catch (e) {
    loadError.value = '商品详情加载失败，可能已被删除或不属于当前账号'
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载分类，编辑模式再加载商品。
onMounted(() => {
  loadCategories()
  loadGoods()
})

// 上传前校验文件类型和大小（5MB）。
function beforeUpload(file) {
  const isImage = file.type && file.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}

// 上传商品主图并回填表单。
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

// 校验表单后新增或更新商品，成功后返回列表。
async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      categoryId: form.categoryId,
      goodsName: form.goodsName.trim(),
      price: form.price,
      unit: form.unit,
      stock: form.stock,
      origin: form.origin.trim() || undefined,
      plantTime: form.plantTime || null,
      traceInfo: form.traceInfo.trim() || undefined,
      intro: form.intro.trim() || undefined,
      imageUrl: form.imageUrl
    }
    if (isEdit.value) {
      await updateGoods(goodsId.value, payload)
      ElMessage.success('已保存，商品重新进入待审核')
    } else {
      await addGoods(payload)
      ElMessage.success('发布成功，等待管理员审核')
    }
    router.push({ name: 'FarmerGoods' })
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">{{ isEdit ? '编辑商品' : '发布商品' }}</h1>
        <p class="admin-page__desc">
          填写商品信息并上传主图；提交后由管理员审核，通过后才会出现在前台。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-button @click="router.push({ name: 'FarmerGoods' })">返回列表</el-button>
      </div>
    </header>

    <el-alert
      v-if="isEdit"
      type="warning"
      :closable="false"
      show-icon
      title="修改商品后会重置为待审核，审核通过前前台暂时不可见。"
    />

    <el-alert
      v-if="loadError"
      class="admin-error"
      type="warning"
      :closable="false"
      show-icon
      :title="loadError"
    >
      <el-button size="small" @click="loadGoods">重新加载</el-button>
    </el-alert>

    <section v-loading="loading" class="admin-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="goods-form-grid">
          <el-form-item label="商品名称" prop="goodsName">
            <el-input v-model="form.goodsName" maxlength="100" placeholder="例如：烟台红富士苹果" />
          </el-form-item>

          <el-form-item label="分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option
                v-for="item in categories"
                :key="item.id"
                :label="item.categoryName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="价格（元）" prop="price">
            <el-input-number
              v-model="form.price"
              :min="0.01"
              :max="99999999"
              :precision="2"
              :step="0.5"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="单位" prop="unit">
            <el-select v-model="form.unit" style="width: 100%">
              <el-option v-for="unit in GOODS_UNITS" :key="unit" :label="unit" :value="unit" />
            </el-select>
          </el-form-item>

          <el-form-item label="库存" prop="stock">
            <el-input-number
              v-model="form.stock"
              :min="0"
              :max="9999999"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="产地">
            <el-input v-model="form.origin" maxlength="100" placeholder="例如：山东烟台" />
          </el-form-item>

          <el-form-item label="种植/采摘时间">
            <el-date-picker
              v-model="form.plantTime"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期（选填）"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="溯源/检测信息">
            <el-input
              v-model="form.traceInfo"
              maxlength="500"
              placeholder="例如：产地直采，农残检测合格（选填）"
            />
          </el-form-item>
        </div>

        <el-form-item label="商品主图" prop="imageUrl">
          <div class="goods-image">
            <el-image class="goods-image__preview" :src="resolveImageUrl(form.imageUrl)" fit="cover">
              <template #error>
                <div class="goods-image__empty">
                  <span>暂无图片</span>
                  <small>请上传商品主图</small>
                </div>
              </template>
            </el-image>

            <div class="goods-image__actions">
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
              <p class="admin-muted">支持 jpg/jpeg/png/gif/webp，最大 5MB；建议 800×500。</p>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="商品简介">
          <el-input
            v-model="form.intro"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="介绍一下产地、口感、规格等（选填）"
          />
        </el-form-item>

        <div class="goods-form-actions">
          <el-button @click="router.push({ name: 'FarmerGoods' })">取消</el-button>
          <el-button type="primary" :loading="saving" @click="submit">
            {{ isEdit ? '保存并重新提交审核' : '保存并提交审核' }}
          </el-button>
        </div>
      </el-form>
    </section>
  </div>
</template>

<style scoped lang="scss">
.goods-form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}

.goods-image {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: flex-start;
}

.goods-image__preview {
  width: 176px;
  height: 110px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 12px;
}

.goods-image__empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 176px;
  height: 110px;
  color: #047857;
}

.goods-image__empty span {
  font-size: 14px;
  font-weight: 600;
}

.goods-image__empty small {
  margin-top: 4px;
  font-size: 11px;
  color: #6b7280;
}

.goods-image__actions {
  flex: 1;
  min-width: 200px;
}

.goods-image__actions p {
  margin-top: 8px;
}

.goods-form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  padding-top: 6px;
}

@media (width <= 800px) {
  .goods-form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
