import request from '@/utils/request'

// ==================== 购物车模块（仅买家可访问） ====================

/** 加购：body { goodsId, num } */
export function addToCart(data) {
  return request.post('/cart/add', data)
}

// 查询当前买家的购物车列表。
export function getCartList(config = {}) {
  return request.get('/cart/list', config)
}

/** 修改数量：body { cartId, num }（传 num=0 表示删除） */
export function updateCartNum(data) {
  return request.put('/cart/num', data)
}

// 删除购物车中的一项。
export function deleteCartItem(id) {
  return request.delete(`/cart/delete/${id}`)
}

// 清空当前买家的购物车。
export function clearCart() {
  return request.delete('/cart/clear')
}

/** 结算预览：body 是 cartId 数组 */
export function previewCart(cartIds) {
  return request.post('/cart/preview', cartIds)
}
