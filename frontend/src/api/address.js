import request from '@/utils/request'

// ==================== 收货地址（仅买家可访问） ====================

// 查询当前买家的收货地址列表。
export function getAddressList(config = {}) {
  return request.get('/address/list', config)
}

/** body { receiverName, receiverPhone, province, city, district, detail, isDefault } */
// 新增收货地址。
export function addAddress(data) {
  return request.post('/address/add', data)
}

// 修改指定收货地址。
export function updateAddress(id, data) {
  return request.put(`/address/update/${id}`, data)
}

// 删除指定收货地址。
export function deleteAddress(id) {
  return request.delete(`/address/delete/${id}`)
}

// 把指定地址设为默认地址。
export function setDefaultAddress(id) {
  return request.put(`/address/default/${id}`)
}
