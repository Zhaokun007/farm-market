package com.example.farm.controller;

import com.example.farm.common.PageResult;
import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.service.UserService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.UserVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/api/admin/user")
public class AdminUserController {

    @Resource
    private UserService userService;

    @GetMapping("/list")
    public Result<PageResult<UserVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword) {
        AuthUtil.checkAdmin();
        return Result.success(userService.adminList(pageNum, pageSize, role, keyword));
    }

    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestParam Integer userId,
                                     @RequestParam Integer status) {
        AuthUtil.checkAdmin();
        userService.updateStatus(LoginUserContext.getUserId(), userId, status);
        return Result.success();
    }
}
