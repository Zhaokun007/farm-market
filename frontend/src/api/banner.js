import request from '@/utils/request'

// ==================== 首页轮播图 ====================

/** 前台公开列表：只返回启用中的轮播图 */
export function getBannerList(config = {}) {
  return request.get('/banner/list', config)
}

// ==================== 管理员轮播图管理 ====================

// 管理员查询全部轮播图，包含禁用中的记录。
export function getAdminBanners(config = {}) {
  return request.get('/admin/banner/list', config)
}

/** body { title, imageUrl, linkGoodsId, sort, status } */
// 新增轮播图（管理员）。
export function addBanner(data) {
  return request.post('/admin/banner/add', data)
}

// 修改轮播图（管理员）。
export function updateBanner(id, data) {
  return request.put(`/admin/banner/update/${id}`, data)
}

// 删除轮播图（管理员）。
export function deleteBanner(id) {
  return request.delete(`/admin/banner/delete/${id}`)
}

/** 启用/禁用：status 1 启用 / 0 禁用 */
export function updateBannerStatus(id, status) {
  return request.put(`/admin/banner/status/${id}`, null, { params: { status } })
}
