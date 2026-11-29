import request from '@/utils/request'

/**
 * 图片上传：multipart 参数名固定为 file，返回相对路径 /upload/yyyyMMdd/uuid.ext。
 * 展示时用 utils/index.js 的 resolveImageUrl 处理，不要重复拼 /api。
 */
export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/upload', formData, { timeout: 30000 })
}
