const ASSET_BASE_URL = import.meta.env.VITE_ASSET_BASE_URL || ''

/**
 * 后端返回的图片是相对路径 /upload/yyyyMMdd/xxx.jpg。
 * 开发环境由 Vite 代理 /upload 转发到 8080，直接用相对路径即可；
 * 生产环境如果前端和后端不同域，用 VITE_ASSET_BASE_URL 拼前缀。
 */
export function resolveImageUrl(path) {
  if (!path) return ''
  if (/^(https?:)?\/\//i.test(path) || path.startsWith('data:')) return path
  // 素材库静态图（frontend/public/images、/demo 演示图）由前端自身提供，不能拼后端资源域名
  if (path.startsWith('/images/') || path.startsWith('/demo/') || path.startsWith('/icons/')) {
    return path
  }
  return `${ASSET_BASE_URL}${path}`
}

/**
 * 金额统一显示两位小数（后端金额是数字，如 59.4 -> 59.40）。
 */
export function formatMoney(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : '0.00'
}
