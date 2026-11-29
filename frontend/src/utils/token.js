/**
 * 前端侧 JWT 解析：只读取 payload 里的 exp 做登录态体验优化。
 * 注意：token 的签名和最终有效性仍由后端 JwtInterceptor 校验，
 * 前端判断只用于“过期就别再带着废 token 发请求”，不能作为安全依据。
 */

/**
 * 解析 JWT payload；格式不对时返回 null。
 */
export function parseJwtPayload(token) {
  if (!token || typeof token !== 'string') return null
  const parts = token.split('.')
  if (parts.length !== 3) return null
  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4)
    return JSON.parse(atob(padded))
  } catch (e) {
    return null
  }
}

/**
 * token 是否已过期或格式不可解析。
 * 没有 exp 的 token 交给后端判断，这里按“未过期”处理，避免误清登录态。
 */
export function isTokenExpired(token) {
  const payload = parseJwtPayload(token)
  if (!payload) return true
  if (!payload.exp) return false
  return Number(payload.exp) * 1000 <= Date.now()
}
