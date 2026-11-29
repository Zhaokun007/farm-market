package com.example.farm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.AddressDTO;
import com.example.farm.entity.Address;
import com.example.farm.mapper.AddressMapper;
import com.example.farm.service.AddressService;
import com.example.farm.vo.AddressVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class AddressServiceImpl extends ServiceImpl<AddressMapper, Address> implements AddressService {

    /** 查询买家的地址列表，默认地址优先、其次按创建时间倒序。 */
    @Override
    public List<AddressVO> list(Integer buyerId) {
        List<Address> addresses = baseMapper.selectList(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, buyerId)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getCreateTime)
                .orderByDesc(Address::getId));
        return addresses.stream().map(this::toVO).collect(Collectors.toList());
    }

    /** 新增地址：校验默认标记，设为默认时先清空旧默认。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Integer buyerId, AddressDTO dto) {
        checkDefaultValue(dto.getIsDefault());
        int isDefault = dto.getIsDefault() == null ? 0 : dto.getIsDefault();
        if (isDefault == 1) {
            clearDefault(buyerId, null);
        }

        Address address = new Address();
        address.setUserId(buyerId);
        copyDtoToEntity(dto, address);
        address.setIsDefault(isDefault);
        if (baseMapper.insert(address) == 0) {
            throw new BusinessException(ResultCode.ERROR.getCode(), "地址保存失败，请重试");
        }
    }

    /** 修改地址：不传默认标记时保留原值，避免误取消默认。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Integer id, Integer buyerId, AddressDTO dto) {
        checkDefaultValue(dto.getIsDefault());
        Address exist = getOwnAddress(id, buyerId);

        Integer isDefault = dto.getIsDefault();
        if (isDefault == null) {
            // 不传默认标记时保留原值，避免编辑地址时意外取消默认
            isDefault = exist.getIsDefault() == null ? 0 : exist.getIsDefault();
        }
        if (isDefault == 1) {
            clearDefault(buyerId, id);
        }

        LambdaUpdateWrapper<Address> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Address::getId, id)
                .eq(Address::getUserId, buyerId)
                .set(Address::getReceiverName, StrUtil.trim(dto.getReceiverName()))
                .set(Address::getReceiverPhone, StrUtil.trim(dto.getReceiverPhone()))
                .set(Address::getProvince, StrUtil.trimToNull(dto.getProvince()))
                .set(Address::getCity, StrUtil.trimToNull(dto.getCity()))
                .set(Address::getDistrict, StrUtil.trimToNull(dto.getDistrict()))
                .set(Address::getDetail, StrUtil.trim(dto.getDetail()))
                .set(Address::getIsDefault, isDefault);
        if (baseMapper.update(null, wrapper) == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "地址更新失败，请刷新后重试");
        }
    }

    /** 删除自己的地址。 */
    @Override
    public void delete(Integer id, Integer buyerId) {
        Address exist = getOwnAddress(id, buyerId);
        baseMapper.deleteById(exist.getId());
    }

    /** 设置默认地址：同一事务内先清空其他默认再设置当前地址。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Integer id, Integer buyerId) {
        Address exist = getOwnAddress(id, buyerId);
        // 同一事务里先清空其他默认，再把当前地址设为默认
        clearDefault(buyerId, null);
        int rows = baseMapper.update(null, new LambdaUpdateWrapper<Address>()
                .eq(Address::getId, exist.getId())
                .eq(Address::getUserId, buyerId)
                .set(Address::getIsDefault, 1));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "地址设置失败，请刷新后重试");
        }
    }

    // ==================== 工具 ====================
    /** 查询地址并校验归属，不存在抛 404、非本人抛 403。 */
    private Address getOwnAddress(Integer id, Integer buyerId) {
        Address address = baseMapper.selectById(id);
        if (address == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "地址不存在");
        }
        if (!Objects.equals(address.getUserId(), buyerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return address;
    }

    /** 清空买家的默认地址标记，可排除指定地址。 */
    private void clearDefault(Integer buyerId, Integer excludeId) {
        LambdaUpdateWrapper<Address> wrapper = new LambdaUpdateWrapper<Address>()
                .eq(Address::getUserId, buyerId)
                .eq(Address::getIsDefault, 1)
                .set(Address::getIsDefault, 0);
        if (excludeId != null) {
            wrapper.ne(Address::getId, excludeId);
        }
        baseMapper.update(null, wrapper);
    }

    /** 校验默认标记只能是 null、0 或 1。 */
    private void checkDefaultValue(Integer isDefault) {
        if (isDefault != null && isDefault != 0 && isDefault != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "默认地址只能是0或1");
        }
    }

    /** 把 DTO 中可编辑字段拷贝到地址实体，并统一去除首尾空格。 */
    private void copyDtoToEntity(AddressDTO dto, Address address) {
        address.setReceiverName(StrUtil.trim(dto.getReceiverName()));
        address.setReceiverPhone(StrUtil.trim(dto.getReceiverPhone()));
        address.setProvince(StrUtil.trimToNull(dto.getProvince()));
        address.setCity(StrUtil.trimToNull(dto.getCity()));
        address.setDistrict(StrUtil.trimToNull(dto.getDistrict()));
        address.setDetail(StrUtil.trim(dto.getDetail()));
    }

    /** 地址实体转 VO。 */
    private AddressVO toVO(Address address) {
        AddressVO vo = new AddressVO();
        vo.setId(address.getId());
        vo.setReceiverName(address.getReceiverName());
        vo.setReceiverPhone(address.getReceiverPhone());
        vo.setProvince(address.getProvince());
        vo.setCity(address.getCity());
        vo.setDistrict(address.getDistrict());
        vo.setDetail(address.getDetail());
        vo.setIsDefault(address.getIsDefault());
        vo.setCreateTime(address.getCreateTime());
        vo.setUpdateTime(address.getUpdateTime());
        return vo;
    }
}
