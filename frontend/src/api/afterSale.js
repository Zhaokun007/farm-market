import request from '@/utils/request'

// ==================== 订单售后（买家） ====================

/** 申请售后：body { orderId, type: REFUND|RETURN|OTHER, reason } */
export function applyAfterSale(data) {
  return request.post('/after-sale/apply', data)
}

/** 当前买家的售后记录 */
export function getMyAfterSales(config = {}) {
  return request.get('/after-sale/buyer/list', config)
}

// ==================== 售后处理（农户 / 管理员） ====================

/** 农户：自己订单的售后列表 */
export function getFarmerAfterSales(params, config = {}) {
  return request.get('/after-sale/farmer/list', { ...config, params })
}

/** 管理员：全部售后列表 */
export function getAdminAfterSales(params, config = {}) {
  return request.get('/admin/after-sale/list', { ...config, params })
}

/** 处理售后：body { afterSaleId, status: 1通过|2拒绝, handleRemark } */
export function handleAfterSale(data) {
  return request.put('/after-sale/handle', data)
}
