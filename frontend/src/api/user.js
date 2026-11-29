import request from '@/utils/request'

// ==================== 用户模块（对应后端 UserController） ====================

/** 登录：返回 { token, user } */
export function login(data) {
  return request.post('/user/login', data)
}

/** 注册：只允许 buyer / farmer */
export function register(data) {
  return request.post('/user/register', data)
}

/** 当前登录用户信息 */
export function getUserInfo(config = {}) {
  return request.get('/user/info', config)
}

/** 修改个人资料（name / phone / avatar） */
export function updateUserInfo(data) {
  return request.put('/user/info', data)
}

/** 修改密码 */
export function updatePassword(data) {
  return request.put('/user/password', data)
}

// ==================== 管理员（对应后端 AdminUserController） ====================

// 管理员分页查询用户，可按角色和关键字筛选。
export function getAdminUserList(params, config = {}) {
  return request.get('/admin/user/list', { ...config, params })
}

/** 封禁 / 解封：status 1 正常，0 封禁 */
export function updateUserStatus(userId, status) {
  return request.put('/admin/user/status', null, { params: { userId, status } })
}
