<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { addAddress, updateAddress } from '@/api/address'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  address: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const isEdit = computed(() => Boolean(props.address?.id))
const title = computed(() => (isEdit.value ? '编辑收货地址' : '新增收货地址'))

const formRef = ref()
const saving = ref(false)
const form = reactive({
  receiverName: '',
  receiverPhone: '',
  province: '',
  city: '',
  district: '',
  detail: '',
  isDefault: false
})

const rules = {
  receiverName: [
    { required: true, message: '请输入收货人', trigger: 'blur' },
    { max: 50, message: '收货人最长 50 个字符', trigger: 'blur' }
  ],
  receiverPhone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  detail: [
    { required: true, message: '请输入详细地址', trigger: 'blur' },
    { max: 200, message: '详细地址最长 200 个字符', trigger: 'blur' }
  ]
}

// 弹窗打开时用当前地址回填表单并清空校验状态。
watch(visible, (open) => {
  if (!open) return
  const address = props.address || {}
  Object.assign(form, {
    receiverName: address.receiverName || '',
    receiverPhone: address.receiverPhone || '',
    province: address.province || '',
    city: address.city || '',
    district: address.district || '',
    detail: address.detail || '',
    isDefault: address.isDefault === 1
  })
  nextTick(() => formRef.value?.clearValidate())
})

// 校验表单后新增或更新地址，成功后通知父组件刷新。
async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      receiverName: form.receiverName.trim(),
      receiverPhone: form.receiverPhone.trim(),
      province: form.province.trim() || undefined,
      city: form.city.trim() || undefined,
      district: form.district.trim() || undefined,
      detail: form.detail.trim(),
      isDefault: form.isDefault ? 1 : 0
    }
    if (isEdit.value) {
      await updateAddress(props.address.id, payload)
      ElMessage.success('地址已更新')
    } else {
      await addAddress(payload)
      ElMessage.success('地址已添加')
    }
    emit('saved')
    visible.value = false
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" :title="title" width="560px" append-to-body>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <div class="address-form__row">
        <el-form-item label="收货人" prop="receiverName">
          <el-input v-model="form.receiverName" maxlength="50" placeholder="请输入收货人姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="receiverPhone">
          <el-input v-model="form.receiverPhone" maxlength="11" placeholder="11 位手机号" />
        </el-form-item>
      </div>

      <div class="address-form__row address-form__row--three">
        <el-form-item label="省">
          <el-input v-model="form.province" maxlength="50" placeholder="如：山东省" />
        </el-form-item>
        <el-form-item label="市">
          <el-input v-model="form.city" maxlength="50" placeholder="如：烟台市" />
        </el-form-item>
        <el-form-item label="区/县">
          <el-input v-model="form.district" maxlength="50" placeholder="如：芝罘区" />
        </el-form-item>
      </div>

      <el-form-item label="详细地址" prop="detail">
        <el-input
          v-model="form.detail"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="街道、门牌号、村组等"
        />
      </el-form-item>

      <el-form-item label="设为默认地址">
        <el-switch v-model="form.isDefault" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.address-form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.address-form__row--three {
  grid-template-columns: 1fr 1fr 1fr;
}

@media (width <= 640px) {
  .address-form__row,
  .address-form__row--three {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
