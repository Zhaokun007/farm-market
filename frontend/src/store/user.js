import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { roleLabel } from '@/utils/constants'

export const TOKEN_KEY = 'farm_token'
export const USER_INFO_KEY = 'farm_user'

// 从 localStorage 恢复用户信息，数据损坏时按未登录处理。
function readStoredUser() {
  try {
    const raw = localStorage.getItem(USER_INFO_KEY)
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    // 本地数据损坏时按未登录处理，避免整个应用起不来
    localStorage.removeItem(USER_INFO_KEY)
    return null
  }
}

/**
 * 登录态：token + userInfo 同时存在于 Pinia 和 localStorage。
 * 刷新页面时从 localStorage 恢复，所以刷新后不用重新登录（token 过期由 401 兜底）。
 */
export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const userInfo = ref(readStoredUser())

  const isLogin = computed(() => Boolean(token.value))
  const role = computed(() => userInfo.value?.role || '')
  const isAdmin = computed(() => role.value === 'admin')
  const isFarmer = computed(() => role.value === 'farmer')
  const isBuyer = computed(() => role.value === 'buyer')
  const displayName = computed(
    () => userInfo.value?.name || userInfo.value?.username || '用户'
  )
  const avatarText = computed(() => displayName.value.slice(0, 1))
  const roleText = computed(() => roleLabel(role.value))

  // 写入或清除 token，并同步 localStorage。
  function setToken(value) {
    token.value = value || ''
    if (token.value) {
      localStorage.setItem(TOKEN_KEY, token.value)
    } else {
      localStorage.removeItem(TOKEN_KEY)
    }
  }

  // 写入或清除用户信息，并同步 localStorage。
  function setUserInfo(info) {
    userInfo.value = info || null
    if (info) {
      localStorage.setItem(USER_INFO_KEY, JSON.stringify(info))
    } else {
      localStorage.removeItem(USER_INFO_KEY)
    }
  }

  /**
   * 登录接口返回 { token, user }，一次写入两处。
   */
  function setLogin(loginResult) {
    if (!loginResult) return
    setToken(loginResult.token)
    setUserInfo(loginResult.user)
  }

  /**
   * 退出登录 / 401 清理。
   */
  function clear() {
    setToken('')
    setUserInfo(null)
  }

  return {
    token,
    userInfo,
    isLogin,
    role,
    roleText,
    isAdmin,
    isFarmer,
    isBuyer,
    displayName,
    avatarText,
    setToken,
    setUserInfo,
    setLogin,
    clear
  }
})
