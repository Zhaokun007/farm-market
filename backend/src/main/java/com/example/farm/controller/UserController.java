package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.LoginDTO;
import com.example.farm.dto.RegisterDTO;
import com.example.farm.dto.UpdateInfoDTO;
import com.example.farm.dto.UpdatePasswordDTO;
import com.example.farm.service.UserService;
import com.example.farm.vo.LoginVO;
import com.example.farm.vo.UserVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserService userService;

    /** 注册账号，只允许买家或农户。 */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody @Valid RegisterDTO dto) {
        userService.register(dto);
        return Result.success();
    }

    /** 登录并返回 token 与用户信息。 */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO dto) {
        return Result.success(userService.login(dto));
    }

    /** 查询当前登录用户信息。 */
    @GetMapping("/info")
    public Result<UserVO> info() {
        return Result.success(userService.getInfo(LoginUserContext.getUserId()));
    }

    /** 修改当前用户的昵称、手机号和头像。 */
    @PutMapping("/info")
    public Result<Void> updateInfo(@RequestBody @Valid UpdateInfoDTO dto) {
        userService.updateInfo(LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /** 修改密码，需校验原密码。 */
    @PutMapping("/password")
    public Result<Void> updatePassword(@RequestBody @Valid UpdatePasswordDTO dto) {
        userService.updatePassword(LoginUserContext.getUserId(), dto);
        return Result.success();
    }
}
