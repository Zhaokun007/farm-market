package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.dto.AddressDTO;
import com.example.farm.entity.Address;
import com.example.farm.vo.AddressVO;

import java.util.List;

public interface AddressService extends IService<Address> {

    /** 查询买家的地址列表，默认地址排在最前。 */
    List<AddressVO> list(Integer buyerId);

    /** 新增地址；设为默认时同事务清空其他默认地址。 */
    void add(Integer buyerId, AddressDTO dto);

    /** 修改地址，只能操作自己的地址。 */
    void update(Integer id, Integer buyerId, AddressDTO dto);

    /** 删除地址，只能操作自己的地址。 */
    void delete(Integer id, Integer buyerId);

    /** 把指定地址设为默认。 */
    void setDefault(Integer id, Integer buyerId);
}
