<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getUserInfo, updatePassword, updateUserInfo } from '@/api/user'
import { uploadImage } from '@/api/upload'
import { useUserStore } from '@/store/user'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { resolveImageUrl } from '@/utils'

const router = useRouter()
const userStore = useUserStore()
const isNarrow = useMediaQuery('(max-width: 640px)')

const loading = ref(false)
const user = computed(() => userStore.userInfo || {})

// 从后端刷新当前用户资料。
async function loadInfo() {
  loading.value = true
  try {
    const data = await getUserInfo({ silent: true })
    userStore.setUserInfo(data)
  } catch (e) {
    // 401 由 request 拦截器处理；其他错误保留本地缓存的资料展示
  } finally {
    loading.value = false
  }
}

// 首次挂载时刷新用户资料。
onMounted(loadInfo)

// ---------------- 编辑资料 ----------------
const editVisible = ref(false)
const profileFormRef = ref()
const saving = ref(false)
const uploading = ref(false)
const profileForm = reactive({
  name: '',
  phone: '',
  avatar: ''
})

const profileRules = {
  name: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称最长 50 个字符', trigger: 'blur' }
  ],
  phone: [
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '请输入正确的 11 位手机号',
      trigger: 'blur'
    }
  ]
}

// 打开资料编辑弹窗并回填当前资料。
function openEdit() {
  Object.assign(profileForm, {
    name: user.value.name || '',
    phone: user.value.phone || '',
    avatar: user.value.avatar || ''
  })
  editVisible.value = true
  nextTick(() => profileFormRef.value?.clearValidate())
}

// 上传前校验头像文件类型和大小（5MB）。
function beforeUpload(file) {
  if (!file.type || !file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('头像不能超过 5MB')
    return false
  }
  return true
}

// 上传头像并回填表单。
async function handleAvatarUpload(options) {
  uploading.value = true
  try {
    const path = await uploadImage(options.file)
    profileForm.avatar = path
    ElMessage.success('头像上传成功，保存后生效')
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    uploading.value = false
  }
}

// 校验后保存资料并刷新本地用户信息。
async function saveProfile() {
  if (!profileFormRef.value) return
  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    await updateUserInfo({
      name: profileForm.name.trim(),
      phone: profileForm.phone.trim() || undefined,
      avatar: profileForm.avatar || undefined
    })
    const info = await getUserInfo({ silent: true })
    userStore.setUserInfo(info)
    ElMessage.success('个人资料已更新')
    editVisible.value = false
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    saving.value = false
  }
}

// ---------------- 修改密码 ----------------
const passwordVisible = ref(false)
const passwordFormRef = ref()
const passwordSaving = ref(false)
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 校验两次输入的新密码是否一致。
function validateConfirmPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '新密码长度为 6—20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 打开修改密码弹窗并清空表单。
function openPassword() {
  Object.assign(passwordForm, {
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  })
  passwordVisible.value = true
  nextTick(() => passwordFormRef.value?.clearValidate())
}

// 校验后修改密码，成功后要求重新登录。
async function savePassword() {
  if (!passwordFormRef.value) return
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return

  if (passwordForm.newPassword === passwordForm.oldPassword) {
    ElMessage.warning('新密码不能与原密码相同')
    return
  }

  passwordSaving.value = true
  try {
    await updatePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    passwordVisible.value = false
    ElMessage.success('密码修改成功，请使用新密码重新登录')
    userStore.clear()
    router.push({ name: 'Login' })
  } catch (e) {
    // 原密码错误等提示由 request.js 统一处理
  } finally {
    passwordSaving.value = false
  }
}

// 手机号脱敏展示，保留前 3 位和后 4 位。
function formatPhone(phone) {
  if (!phone || phone.length !== 11) return phone || '未填写'
  return `${phone.slice(0, 3)}****${phone.slice(7)}`
}
</script>

<template>
  <section v-loading="loading" class="app-container page profile-page">
    <header class="profile-head">
      <div>
        <h1 class="page-title">个人中心</h1>
        <p class="page-desc">
          查看和修改账号资料；昵称、手机号、头像可自行修改，账号与角色不可修改。
        </p>
      </div>
      <el-button @click="loadInfo">刷新资料</el-button>
    </header>

    <section class="profile-hero">
      <el-image
        v-if="user.avatar"
        class="profile-avatar"
        :src="resolveImageUrl(user.avatar)"
        :alt="userStore.displayName"
        fit="cover"
      >
        <template #error>
          <span class="profile-avatar__text">{{ userStore.avatarText }}</span>
        </template>
      </el-image>
      <span v-else class="profile-avatar">
        <span class="profile-avatar__text">{{ userStore.avatarText }}</span>
      </span>

      <div class="profile-hero__main">
        <h2>{{ userStore.displayName }}</h2>
        <p class="profile-hero__sub">
          <span>@{{ user.username || '-' }}</span>
          <el-tag size="small" type="success" effect="plain">{{ userStore.roleText }}</el-tag>
          <el-tag
            size="small"
            :type="user.status === 0 ? 'danger' : 'success'"
            effect="plain"
          >
            {{ user.status === 0 ? '已封禁' : '账号正常' }}
          </el-tag>
        </p>
        <p class="profile-hero__phone">手机号：{{ formatPhone(user.phone) }}</p>
      </div>

      <div class="profile-hero__actions">
        <el-button type="primary" @click="openEdit">编辑资料</el-button>
        <el-button @click="openPassword">修改密码</el-button>
      </div>
    </section>

    <section class="profile-card">
      <header class="profile-card__head">
        <h2>账号信息</h2>
        <span class="profile-card__hint">账号 ID 与注册时间不可修改</span>
      </header>

      <el-descriptions :column="isNarrow ? 1 : 2" border>
        <el-descriptions-item label="账号">{{ user.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="用户 ID">{{ user.id ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ user.name || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">{{ userStore.roleText }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ formatPhone(user.phone) }}</el-descriptions-item>
        <el-descriptions-item label="账号状态">
          {{ user.status === 0 ? '已封禁' : '正常' }}
        </el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ user.createTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="最近登录">{{ user.lastLoginTime || '-' }}</el-descriptions-item>
      </el-descriptions>
    </section>

    <section class="profile-tip">
      <h3>账号安全</h3>
      <p>修改密码需要验证原密码；修改成功后会退出登录，请使用新密码重新登录。</p>
      <el-button type="primary" plain @click="openPassword">修改密码</el-button>
    </section>

    <!-- 编辑资料 -->
    <el-dialog v-model="editVisible" title="编辑个人资料" width="min(520px, 92vw)">
      <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top">
        <el-form-item label="头像">
          <div class="avatar-edit">
            <el-image
              v-if="profileForm.avatar"
              class="avatar-edit__preview"
              :src="resolveImageUrl(profileForm.avatar)"
              fit="cover"
            >
              <template #error>
                <span class="avatar-edit__text">{{ userStore.avatarText }}</span>
              </template>
            </el-image>
            <span v-else class="avatar-edit__preview">
              <span class="avatar-edit__text">{{ userStore.avatarText }}</span>
            </span>

            <div class="avatar-edit__actions">
              <el-upload
                :show-file-list="false"
                accept="image/*"
                :before-upload="beforeUpload"
                :http-request="handleAvatarUpload"
              >
                <el-button :loading="uploading" type="primary" plain>
                  {{ profileForm.avatar ? '更换头像' : '上传头像' }}
                </el-button>
              </el-upload>
              <p class="avatar-edit__hint">支持 jpg/png/webp，最大 5MB；保存后生效。</p>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="昵称" prop="name">
          <el-input v-model="profileForm.name" maxlength="50" show-word-limit />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="profileForm.phone"
            maxlength="11"
            placeholder="选填，11 位手机号"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="uploading" @click="saveProfile">
          保存资料
        </el-button>
      </template>
    </el-dialog>

    <!-- 修改密码 -->
    <el-dialog v-model="passwordVisible" title="修改密码" width="min(460px, 92vw)">
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-position="top"
      >
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="passwordForm.oldPassword"
            type="password"
            show-password
            maxlength="20"
            placeholder="请输入当前登录密码"
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            show-password
            maxlength="20"
            placeholder="6—20 位，不能与原密码相同"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            show-password
            maxlength="20"
            placeholder="再次输入新密码"
          />
        </el-form-item>
      </el-form>

      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="修改成功后会自动退出登录，请使用新密码重新登录。"
      />

      <template #footer>
        <el-button @click="passwordVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSaving" @click="savePassword">
          确认修改
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped lang="scss">
.profile-head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}

.profile-hero {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  align-items: center;
  padding: 24px;
  background:
    radial-gradient(circle at 92% 0%, rgb(16 185 129 / 10%), transparent 42%),
    #fff;
  border: 1px solid var(--farm-border);
  border-radius: 18px;
}

.profile-avatar {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 88px;
  height: 88px;
  overflow: hidden;
  font-size: 30px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #34d399, #059669);
  border-radius: 50%;
}

.profile-avatar :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-avatar__text {
  color: #fff;
}

.profile-hero__main {
  flex: 1;
  min-width: 200px;
}

.profile-hero__main h2 {
  font-size: 23px;
  font-weight: 700;
  color: #0f172a;
}

.profile-hero__sub {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-top: 8px;
  font-size: 12.5px;
  color: #64748b;
}

.profile-hero__phone {
  margin-top: 8px;
  font-size: 12.5px;
  color: #94a3b8;
}

.profile-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.profile-card {
  padding: 18px 20px;
  margin-top: 16px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.profile-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 14px;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
}

.profile-card__head h2 {
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.profile-card__hint {
  font-size: 12px;
  color: #94a3b8;
}

.profile-tip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  margin-top: 16px;
  background-color: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 14px;
}

.profile-tip h3 {
  font-size: 14px;
  font-weight: 600;
  color: #065f46;
}

.profile-tip p {
  flex: 1;
  min-width: 220px;
  font-size: 12.5px;
  color: #64748b;
}

.avatar-edit {
  display: flex;
  gap: 16px;
  align-items: center;
}

.avatar-edit__preview {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 76px;
  height: 76px;
  overflow: hidden;
  font-size: 26px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #34d399, #059669);
  border-radius: 50%;
}

.avatar-edit__preview :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-edit__text {
  color: #fff;
}

.avatar-edit__hint {
  margin-top: 6px;
  font-size: 11.5px;
  color: #94a3b8;
}

@media (width <= 640px) {
  .profile-hero {
    padding: 18px;
  }

  .profile-avatar {
    width: 72px;
    height: 72px;
    font-size: 25px;
  }

  .profile-hero__actions {
    width: 100%;
  }

  .profile-hero__actions .el-button {
    flex: 1;
  }

  .profile-card {
    padding: 14px;
  }
}
</style>
