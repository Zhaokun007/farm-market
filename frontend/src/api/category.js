import request from '@/utils/request'

// ==================== 分类模块 ====================

/** 公开分类列表（游客可访问）；config 可传 { silent: true } 关闭全局错误提示 */
export function getCategoryList(config = {}) {
  return request.get('/category/list', config)
}

// ==================== 管理员分类维护（AdminCategoryController） ====================

// 管理员查询分类列表，包含每个分类下的商品数量。
export function getAdminCategoryList(config = {}) {
  return request.get('/admin/category/list', config)
}

// 新增分类（管理员）。
export function addCategory(data) {
  return request.post('/admin/category/add', data)
}

// 修改分类（管理员）。
export function updateCategory(id, data) {
  return request.put(`/admin/category/update/${id}`, data)
}

// 删除分类（管理员）。
export function deleteCategory(id) {
  return request.delete(`/admin/category/delete/${id}`)
}
