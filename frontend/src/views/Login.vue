<script setup>
import { nextTick, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, register } from '@/api/user'
import { useUserStore } from '@/store/user'
import { ROLE_OPTIONS } from '@/utils/constants'
import logoUrl from '@/assets/logo.svg'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const LAST_USERNAME_KEY = 'farm_last_username'

const activeTab = ref(route.query.tab === 'register' ? 'register' : 'login')

// ---------------- 登录 ----------------
const rememberedUsername = localStorage.getItem(LAST_USERNAME_KEY) || ''
const loginFormRef = ref()
const passwordInputRef = ref()
const loginForm = reactive({
  username: rememberedUsername,
  password: ''
})
const rememberAccount = ref(Boolean(rememberedUsername))
const loginRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const loginLoading = ref(false)

// 校验表单后登录，记住账号并按 redirect 跳转。
async function handleLogin() {
  if (!loginFormRef.value) return
  const valid = await loginFormRef.value.validate().catch(() => false)
  if (!valid) return

  loginLoading.value = true
  try {
    const data = await login({
      username: loginForm.username.trim(),
      password: loginForm.password
    })
    userStore.setLogin(data)

    if (rememberAccount.value) {
      localStorage.setItem(LAST_USERNAME_KEY, loginForm.username.trim())
    } else {
      localStorage.removeItem(LAST_USERNAME_KEY)
    }

    ElMessage.success(`欢迎回来，${userStore.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.replace(redirect || '/')
  } catch (e) {
    // 错误提示已由 request.js 统一处理（401 还会清理登录态），这里只负责复位 loading
  } finally {
    loginLoading.value = false
  }
}

// ---------------- 注册 ----------------
const registerFormRef = ref()
const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  phone: '',
  role: 'buyer'
})
const registerRules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 4, max: 20, message: '账号长度需在 4-20 位之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需在 6-20 位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== registerForm.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}
const registerLoading = ref(false)

// 校验表单后注册，成功后切回登录页签。
async function handleRegister() {
  if (!registerFormRef.value) return
  const valid = await registerFormRef.value.validate().catch(() => false)
  if (!valid) return

  registerLoading.value = true
  try {
    await register({
      username: registerForm.username.trim(),
      password: registerForm.password,
      phone: registerForm.phone || undefined,
      role: registerForm.role
    })
    ElMessage.success('注册成功，请使用新账号登录')
    loginForm.username = registerForm.username.trim()
    loginForm.password = ''
    rememberAccount.value = true
    activeTab.value = 'login'
    await nextTick()
    passwordInputRef.value?.focus()
  } catch (e) {
    // 错误提示已由 request.js 统一处理
  } finally {
    registerLoading.value = false
  }
}

// ---------------- 交互 ----------------
// 切换登录或注册页签并同步路由 query。
function switchTab(tab) {
  activeTab.value = tab
  router.replace({
    query: { ...route.query, tab: tab === 'register' ? 'register' : undefined }
  })
}

// 选择注册角色并重新校验该字段。
function selectRole(role) {
  registerForm.role = role
  registerFormRef.value?.validateField('role').catch(() => {})
}

// 直接访问 /login?tab=register 时同步 Tab
watch(
  () => route.query.tab,
  (tab) => {
    activeTab.value = tab === 'register' ? 'register' : 'login'
  }
)
</script>

<template>
  <div class="auth-page">
    <router-link class="auth-back" to="/">← 返回首页</router-link>

    <section class="auth-card">
      <aside class="auth-intro">
        <div class="auth-intro__brand">
          <img class="auth-intro__logo" :src="logoUrl" alt="助农集市" />
          <div class="auth-intro__brand-text">
            <strong>助农集市</strong>
            <span>农村农产品线上展销平台</span>
          </div>
        </div>

        <h1 class="auth-intro__title">
          把田间地头的鲜货<br />
          送到千家万户的餐桌
        </h1>

        <ul class="auth-intro__points">
          <li>产地直供：农户自己发布，减少中间环节</li>
          <li>审核上架：管理员把关，买得放心</li>
          <li>订单直达：订单与收入实时可查</li>
        </ul>

        <p class="auth-intro__footer">助农增收 · 从一单开始</p>

        <span class="auth-intro__blob auth-intro__blob--a" aria-hidden="true"></span>
        <span class="auth-intro__blob auth-intro__blob--b" aria-hidden="true"></span>
      </aside>

      <div class="auth-form">
        <header class="auth-form__head">
          <h2>{{ activeTab === 'login' ? '欢迎回来' : '创建账号' }}</h2>
          <p>
            {{
              activeTab === 'login'
                ? '登录后可以下单、查看订单；农户可管理自己的商品'
                : '注册买家或农户账号，开始你的助农之旅'
            }}
          </p>
        </header>

        <div class="auth-switch">
          <button
            type="button"
            :class="{ 'is-active': activeTab === 'login' }"
            @click="switchTab('login')"
          >
            登录
          </button>
          <button
            type="button"
            :class="{ 'is-active': activeTab === 'register' }"
            @click="switchTab('register')"
          >
            注册
          </button>
        </div>

        <!-- 登录 -->
        <el-form
          v-if="activeTab === 'login'"
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          size="large"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="loginForm.username"
              placeholder="请输入账号"
              autocomplete="username"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              ref="passwordInputRef"
              v-model="loginForm.password"
              type="password"
              show-password
              placeholder="请输入密码"
              autocomplete="current-password"
            />
          </el-form-item>

          <div class="login-options">
            <el-checkbox v-model="rememberAccount">记住账号</el-checkbox>
            <span class="login-options__hint">忘记密码请联系管理员重置</span>
          </div>

          <el-button
            class="auth-submit"
            type="primary"
            size="large"
            native-type="submit"
            :loading="loginLoading"
          >
            登录
          </el-button>

          <p class="auth-tip">
            还没有账号？
            <el-link type="primary" underline="never" @click="switchTab('register')">
              立即注册
            </el-link>
          </p>
        </el-form>

        <!-- 注册 -->
        <el-form
          v-else
          ref="registerFormRef"
          :model="registerForm"
          :rules="registerRules"
          label-position="top"
          size="large"
          @submit.prevent="handleRegister"
        >
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="registerForm.username"
              placeholder="4-20 位，登录用"
              autocomplete="username"
              clearable
            />
          </el-form-item>

          <div class="auth-form__row">
            <el-form-item label="密码" prop="password">
              <el-input
                v-model="registerForm.password"
                type="password"
                show-password
                placeholder="6-20 位"
                autocomplete="new-password"
              />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                show-password
                placeholder="再输入一次"
                autocomplete="new-password"
              />
            </el-form-item>
          </div>

          <el-form-item label="手机号（选填）" prop="phone">
            <el-input
              v-model="registerForm.phone"
              placeholder="11 位手机号，方便联系"
              clearable
            />
          </el-form-item>

          <el-form-item label="我是" prop="role">
            <div class="role-cards">
              <button
                v-for="option in ROLE_OPTIONS"
                :key="option.value"
                type="button"
                class="role-card"
                :class="{ 'is-active': registerForm.role === option.value }"
                @click="selectRole(option.value)"
              >
                <strong>{{ option.label }}</strong>
                <small>
                  {{ option.value === 'buyer' ? '下单买菜、管理订单' : '发布农产品、处理订单' }}
                </small>
              </button>
            </div>
          </el-form-item>

          <el-button
            class="auth-submit"
            type="primary"
            size="large"
            native-type="submit"
            :loading="registerLoading"
          >
            注册
          </el-button>

          <p class="auth-tip">
            已有账号？
            <el-link type="primary" underline="never" @click="switchTab('login')">
              返回登录
            </el-link>
          </p>
        </el-form>

        <p class="auth-note">登录即表示同意《平台服务协议》与《隐私政策》</p>
      </div>
    </section>

    <footer class="auth-copyright">© 2026 助农集市 · 农村农产品线上展销平台</footer>
  </div>
</template>

<style scoped lang="scss">
.auth-page {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 48px 20px 28px;
  overflow: hidden;
  background:
    radial-gradient(circle at 12% 18%, rgb(52 211 153 / 30%), transparent 38%),
    linear-gradient(150deg, #064e3b 0%, #059669 55%, #34d399 100%);
}

.auth-back {
  position: absolute;
  top: 24px;
  left: 28px;
  z-index: 2;
  font-size: 13px;
  color: rgb(255 255 255 / 78%);
  transition: color 0.2s;
}

.auth-back:hover {
  color: #fff;
}

.auth-card {
  display: grid;
  grid-template-columns: minmax(0, 0.92fr) minmax(0, 1.08fr);
  width: min(940px, 100%);
  overflow: hidden;
  background-color: #fff;
  border-radius: 22px;
  box-shadow: 0 30px 70px rgb(4 120 87 / 32%);
}

.auth-intro {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 38px 34px 32px;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(150deg, #064e3b 0%, #059669 62%, #10b981 100%);
}

.auth-intro__brand {
  position: relative;
  z-index: 2;
  display: flex;
  gap: 12px;
  align-items: center;
}

.auth-intro__logo {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  box-shadow: 0 4px 14px rgb(0 0 0 / 18%);
}

.auth-intro__brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.auth-intro__brand-text strong {
  font-size: 18px;
  letter-spacing: 0.5px;
}

.auth-intro__brand-text span {
  font-size: 11px;
  opacity: 0.82;
}

.auth-intro__title {
  position: relative;
  z-index: 2;
  margin: 34px 0 20px;
  font-size: clamp(20px, 2vw, 26px);
  font-weight: 700;
  line-height: 1.45;
  letter-spacing: 0.5px;
}

.auth-intro__points {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0;
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(255 255 255 / 88%);
  list-style: none;
}

.auth-intro__points li {
  position: relative;
  padding-left: 18px;
}

.auth-intro__points li::before {
  position: absolute;
  top: 9px;
  left: 0;
  width: 6px;
  height: 6px;
  content: '';
  background-color: #a7f3d0;
  border-radius: 50%;
}

.auth-intro__footer {
  position: relative;
  z-index: 2;
  margin-top: auto;
  padding-top: 32px;
  font-size: 12px;
  letter-spacing: 2px;
  opacity: 0.72;
}

.auth-intro__blob {
  position: absolute;
  background-color: rgb(255 255 255 / 10%);
  border-radius: 50%;
}

.auth-intro__blob--a {
  top: -80px;
  right: -70px;
  width: 220px;
  height: 220px;
}

.auth-intro__blob--b {
  right: -90px;
  bottom: -120px;
  width: 280px;
  height: 280px;
  background-color: rgb(255 255 255 / 7%);
}

.auth-form {
  display: flex;
  flex-direction: column;
  padding: 34px 38px 24px;
}

.auth-form__head h2 {
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
}

.auth-form__head p {
  margin-top: 6px;
  font-size: 13px;
  color: #64748b;
}

.auth-switch {
  display: flex;
  gap: 4px;
  padding: 4px;
  margin: 20px 0 18px;
  background-color: #f1f5f9;
  border-radius: 12px;
}

.auth-switch button {
  flex: 1;
  padding: 8px;
  font: inherit;
  font-size: 14px;
  color: #64748b;
  cursor: pointer;
  background-color: transparent;
  border: 0;
  border-radius: 9px;
  transition: all 0.18s;
}

.auth-switch button.is-active {
  font-weight: 600;
  color: #047857;
  background-color: #fff;
  box-shadow: 0 1px 4px rgb(15 23 42 / 12%);
}

.login-options {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  align-items: center;
  justify-content: space-between;
  margin: 2px 0 16px;
  font-size: 13px;
}

.login-options__hint {
  font-size: 12px;
  color: #94a3b8;
}

.auth-submit {
  width: 100%;
  margin-top: 2px;
}

.auth-tip {
  margin-top: 16px;
  font-size: 13px;
  color: #64748b;
  text-align: center;
}

.auth-note {
  margin-top: auto;
  padding-top: 20px;
  font-size: 11px;
  color: #94a3b8;
  text-align: center;
}

.auth-form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.role-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  width: 100%;
}

.role-card {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 11px 14px;
  font: inherit;
  text-align: left;
  cursor: pointer;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  transition: all 0.18s;
}

.role-card strong {
  font-size: 14px;
  color: #0f172a;
}

.role-card small {
  font-size: 12px;
  line-height: 1.5;
  color: #94a3b8;
}

.role-card:hover {
  border-color: rgb(16 185 129 / 55%);
}

.role-card.is-active {
  background-color: #ecfdf5;
  border-color: #10b981;
  box-shadow: inset 0 0 0 1px #10b981;
}

.role-card.is-active strong {
  color: #047857;
}

.auth-copyright {
  margin-top: 22px;
  font-size: 12px;
  color: rgb(255 255 255 / 72%);
}

@media (width <= 860px) {
  .auth-page {
    justify-content: flex-start;
    padding: 22px 14px 24px;
    background: linear-gradient(160deg, #ecfdf5 0%, #f5f7f6 65%);
  }

  .auth-back {
    position: static;
    align-self: flex-start;
    margin-bottom: 12px;
    color: #047857;
  }

  .auth-card {
    grid-template-columns: 1fr;
    box-shadow: 0 18px 40px rgb(6 95 70 / 14%);
  }

  .auth-intro {
    padding: 24px 22px;
  }

  .auth-intro__title,
  .auth-intro__points,
  .auth-intro__footer {
    display: none;
  }

  .auth-intro__brand-text strong {
    font-size: 16px;
  }

  .auth-form {
    padding: 24px 20px 20px;
  }

  .auth-form__row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .auth-copyright {
    color: #94a3b8;
  }
}
</style>
