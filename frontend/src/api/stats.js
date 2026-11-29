import request from '@/utils/request'

// ==================== 统计模块 ====================

/** 管理员全站统计：userCount / goodsCount / orderCount / totalSales */
export function getAdminStats(config = {}) {
  return request.get('/admin/stats', config)
}

/** 管理员订单状态分布：status / statusName / count（0—4 全部返回） */
export function getAdminOrderStatusStats(config = {}) {
  return request.get('/admin/stats/order-status', config)
}

/** 管理员最近 N 天订单数/销售额趋势，days 默认 7、最大 30 */
export function getAdminTrend(days = 7, config = {}) {
  return request.get('/admin/stats/trend', { ...config, params: { days } })
}

/** 农户经营统计：myGoodsCount / mySales / myIncome */
export function getFarmerStats(config = {}) {
  return request.get('/stats/farmer', config)
}

/** 热门商品排行（游客可访问），limit 最大 50 */
export function getGoodsRanking(limit = 10, config = {}) {
  return request.get('/stats/goods/ranking', { ...config, params: { limit } })
}
