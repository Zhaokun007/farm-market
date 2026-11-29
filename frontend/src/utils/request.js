import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/store/user'

// 开发环境走 Vite 代理（/api -> http://localhost:8080），生产环境可用 VITE_API_BASE_URL 覆盖
const BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

const service = axios.create({
  baseURL: BASE_URL,
  timeout: 15000
})

// 并发请求同时返回 401 时，只跳转一次、只提示一次
let redirecting = false

/**
 * 清理登录态并回到登录页，redirect 记录当前页面，登录后可跳回。
 */
function redirectToLogin(message) {
  const userStore = useUserStore()
  userStore.clear()

  if (redirecting) return
  redirecting = true
  ElMessage.error(message || '登录已失效，请重新登录')

  const current = router.currentRoute.value
  const redirect = current.fullPath && current.fullPath !== '/login' ? current.fullPath : '/'
  router
    .replace({ name: 'Login', query: { redirect } })
    .catch(() => {})
    .finally(() => {
      setTimeout(() => {
        redirecting = false
      }, 800)
    })
}

// ---------------- 请求拦截：自动携带 token ----------------
service.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      // 后端约定的请求头名就是 token，不是 Authorization: Bearer
      config.headers['token'] = userStore.token
    }
    return config
  },
  (error) => Promise.reject(error)
)

// ---------------- 响应拦截：统一处理 code / 401 / 403 ----------------
service.interceptors.response.use(
  async (response) => {
    // 文件下载（Excel 导出）走 blob，调用方需要拿 headers 判断 Content-Type，直接返回完整响应
    const responseType = response.config.responseType
    if (responseType === 'blob' || responseType === 'arraybuffer') {
      // 导出接口鉴权失败时，后端以 HTTP 200 + JSON（code=401/403）返回。
      // 如果不先识别，过期/封禁 token 会被当成文件继续下载，而且不会触发重新登录。
      if (response.data instanceof Blob) {
        const contentType = (response.headers['content-type'] || '').toLowerCase()
        if (contentType.includes('application/json')) {
          try {
            const payload = JSON.parse(await response.data.text())
            const banned = payload && payload.code === 403 && /封禁|禁用|冻结/.test(payload.msg || '')
            if (payload && (payload.code === 401 || banned)) {
              redirectToLogin(payload.msg)
              return Promise.reject(new Error(payload.msg || '未登录或登录已过期'))
            }
          } catch (e) {
            // 不是 JSON 或读取失败：保持原响应，交给调用方按原逻辑处理
          }
        }
      }
      return response
    }

    const res = response.data
    // 请求配置里带 silent: true 时只 reject，不弹全局提示（首页异步加载等场景自己展示错误态）
    const silent = response.config && response.config.silent === true

    if (res && res.code === 200) {
      // 业务数据直接抛给调用方，页面里不用每次写 res.data.data
      return res.data
    }

    if (res && res.code === 401) {
      redirectToLogin(res.msg)
      return Promise.reject(new Error(res.msg || '未登录或登录已过期'))
    }

    if (res && res.code === 403) {
      const msg = res.msg || '无权限访问'
      if (/封禁|禁用|冻结/.test(msg)) {
        // 登录接口返回「账号已被封禁」：清掉本地登录态，回登录页
        redirectToLogin(msg)
      } else if (!silent) {
        ElMessage.error(msg)
      }
      return Promise.reject(new Error(msg))
    }

    const msg = (res && res.msg) || '请求失败'
    if (!silent) {
      ElMessage.error(msg)
    }
    return Promise.reject(new Error(msg))
  },
  (error) => {
    if (axios.isCancel(error)) return Promise.reject(error)

    const status = error.response && error.response.status
    const data = error.response && error.response.data
    const silent = error.config && error.config.silent === true

    if (status === 401) {
      redirectToLogin(data && data.msg)
      return Promise.reject(error)
    }
    if (status === 403) {
      const msg = (data && data.msg) || '无权限访问'
      if (/封禁|禁用|冻结/.test(msg)) {
        redirectToLogin(msg)
      } else if (!silent) {
        ElMessage.error(msg)
      }
      return Promise.reject(error)
    }

    const message = status
      ? `请求失败（HTTP ${status}）`
      : '无法连接后端服务，请确认 SpringBoot 已在 8080 端口启动'
    if (!silent) {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default service
