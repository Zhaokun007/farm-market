import request from '@/utils/request'

// ==================== 买家订单接口 ====================

/** 下单：body { cartIds, addressId, remark }，返回本次创建的订单列表 */
export function createOrder(data) {
  return request.post('/order/create', data)
}

// 买家付款（模拟支付）。
export function payOrder(id) {
  return request.put(`/order/pay/${id}`)
}

// 买家确认收货。
export function receiveOrder(id) {
  return request.put(`/order/receive/${id}`)
}

// 买家取消待付款订单。
export function cancelOrder(id) {
  return request.put(`/order/cancel/${id}`)
}

/** 买家订单列表：pageNum / pageSize / orderStatus */
export function getBuyerOrderList(params, config = {}) {
  return request.get('/order/buyer/list', { ...config, params })
}

// ==================== 农户订单接口 ====================

/** 发货：body { orderId, logisticsNo } */
export function sendOrder(data) {
  return request.put('/order/send', data)
}

/** 农户订单列表：pageNum / pageSize / orderStatus */
export function getFarmerOrderList(params, config = {}) {
  return request.get('/order/farmer/list', { ...config, params })
}

/** 农户导出自己的订单（xlsx，需要用 blob + token 请求头） */
export function exportFarmerOrders() {
  return request.get('/order/farmer/export', { responseType: 'blob' })
}

// ==================== 通用详情 / 管理员 ====================

/** 订单详情：买家、农户看自己的，管理员看全量 */
export function getOrderDetail(id, config = {}) {
  return request.get(`/order/detail/${id}`, config)
}

/** 管理员订单列表：pageNum / pageSize / orderStatus / orderNo */
export function getAdminOrderList(params, config = {}) {
  return request.get('/admin/order/list', { ...config, params })
}

/** 管理员导出全量订单（xlsx） */
export function exportAdminOrders(params) {
  return request.get('/admin/order/export', { params, responseType: 'blob' })
}
