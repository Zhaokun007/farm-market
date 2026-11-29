package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.AddressDTO;
import com.example.farm.service.AddressService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.AddressVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/address")
public class AddressController {

    @Resource
    private AddressService addressService;

    /** 查询当前买家的收货地址列表。 */
    @GetMapping("/list")
    public Result<List<AddressVO>> list() {
        AuthUtil.checkBuyer();
        return Result.success(addressService.list(LoginUserContext.getUserId()));
    }

    /** 新增收货地址。 */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid AddressDTO dto) {
        AuthUtil.checkBuyer();
        addressService.add(LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /** 修改指定收货地址，Service 内校验地址归属。 */
    @PutMapping("/update/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody @Valid AddressDTO dto) {
        AuthUtil.checkBuyer();
        addressService.update(id, LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /** 删除指定收货地址。 */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        AuthUtil.checkBuyer();
        addressService.delete(id, LoginUserContext.getUserId());
        return Result.success();
    }

    /** 把指定地址设为默认，并取消同买家其他默认地址。 */
    @PutMapping("/default/{id}")
    public Result<Void> setDefault(@PathVariable Integer id) {
        AuthUtil.checkBuyer();
        addressService.setDefault(id, LoginUserContext.getUserId());
        return Result.success();
    }
}
