import request from '@/utils/request'

// ==================== 公开商品接口（游客可访问） ====================

/** 公开列表：pageNum / pageSize / categoryId / keyword / sortBy（latest|sales|priceAsc|priceDesc） */
export function getGoodsList(params, config = {}) {
  return request.get('/goods/list', { ...config, params })
}

// 公开商品详情，仅审核通过且上架的商品可见。
export function getGoodsDetail(id, config = {}) {
  return request.get(`/goods/detail/${id}`, config)
}

// ==================== 农户商品接口 ====================

// 农户分页查询自己的商品。
export function getMyGoodsList(params, config = {}) {
  return request.get('/goods/my/list', { ...config, params })
}

// 农户查看自己的商品详情，包含审核状态。
export function getMyGoodsDetail(id, config = {}) {
  return request.get(`/goods/my/detail/${id}`, config)
}

/** 发布商品（成功不返回 id） */
export function addGoods(data) {
  return request.post('/goods/add', data)
}

// 修改商品，修改后重新进入待审核。
export function updateGoods(id, data) {
  return request.put(`/goods/update/${id}`, data)
}

/** 上下架：isSale 1 上架 / 0 下架 */
export function updateGoodsSale(id, isSale) {
  return request.put(`/goods/sale/${id}`, null, { params: { isSale } })
}

// 逻辑删除商品。
export function deleteGoods(id) {
  return request.delete(`/goods/delete/${id}`)
}

// ==================== 管理员商品接口（AdminGoodsController） ====================

// 管理员分页查询商品，可按审核状态和关键字筛选。
export function getAdminGoodsList(params, config = {}) {
  return request.get('/admin/goods/list', { ...config, params })
}

/** 审核：body { goodsId, auditStatus(1通过/2拒绝), rejectReason } */
export function auditGoods(data) {
  return request.put('/admin/goods/audit', data)
}
