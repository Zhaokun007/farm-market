import request from '@/utils/request'

// ==================== 留言模块 ====================

/** 商品留言公开列表（游客可访问） */
export function getMessageList(goodsId, config = {}) {
  return request.get(`/message/list/${goodsId}`, config)
}

/** 买家留言：body { goodsId, content } */
export function addMessage(data) {
  return request.post('/message/add', data)
}

/** 买家自己的留言历史 */
export function getMyMessages(config = {}) {
  return request.get('/message/my', config)
}

/** 农户查看自己商品的留言 */
export function getFarmerMessages(params, config = {}) {
  return request.get('/message/farmer/list', { ...config, params })
}

/** 农户回复：body { messageId, reply } */
export function replyMessage(data) {
  return request.put('/message/reply', data)
}

// ==================== 管理员留言（AdminMessageController） ====================

// 管理员查询全部留言，可按内容搜索。
export function getAdminMessageList(params, config = {}) {
  return request.get('/admin/message/list', { ...config, params })
}

/** 隐藏违规留言 */
export function hideMessage(id) {
  return request.put(`/admin/message/hide/${id}`)
}
