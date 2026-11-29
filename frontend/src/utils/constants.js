// 与后端/公共规范对齐的枚举，页面里直接复用，避免各处手写魔法值

// 角色：后端只认 buyer / farmer / admin
export const ROLE_LABELS = {
  buyer: '买家',
  farmer: '农户',
  admin: '管理员'
}

// 注册接口只开放买家、农户；管理员不开放注册
export const ROLE_OPTIONS = [
  { value: 'buyer', label: '买家' },
  { value: 'farmer', label: '农户' }
]

// 订单状态：0 待付款 / 1 待发货 / 2 已发货 / 3 已完成 / 4 已取消
export const ORDER_STATUS = {
  0: '待付款',
  1: '待发货',
  2: '已发货',
  3: '已完成',
  4: '已取消'
}

export const ORDER_STATUS_TAG = {
  0: 'warning',
  1: 'primary',
  2: 'info',
  3: 'success',
  4: 'info'
}

// 商品审核状态：0 待审核 / 1 审核通过 / 2 审核拒绝
export const AUDIT_STATUS = {
  0: '待审核',
  1: '审核通过',
  2: '审核拒绝'
}

export const AUDIT_STATUS_TAG = {
  0: 'warning',
  1: 'success',
  2: 'danger'
}

// 后端校验的商品单位白名单
export const GOODS_UNITS = ['斤', '公斤', '箱', '袋', '份', '个']

// 订单售后：类型与状态
export const AFTER_SALE_TYPES = {
  REFUND: '仅退款',
  RETURN: '退货退款',
  OTHER: '其他问题'
}

export const AFTER_SALE_STATUS = {
  0: '待处理',
  1: '已处理',
  2: '已拒绝'
}

export const AFTER_SALE_STATUS_TAG = {
  0: 'warning',
  1: 'success',
  2: 'danger'
}

// 把角色标识转成中文名称，未知角色按游客展示。
export function roleLabel(role) {
  return ROLE_LABELS[role] || '游客'
}
