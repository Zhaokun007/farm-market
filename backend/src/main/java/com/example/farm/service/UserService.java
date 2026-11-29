package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.common.PageResult;
import com.example.farm.dto.LoginDTO;
import com.example.farm.dto.RegisterDTO;
import com.example.farm.dto.UpdateInfoDTO;
import com.example.farm.dto.UpdatePasswordDTO;
import com.example.farm.entity.User;
import com.example.farm.vo.LoginVO;
import com.example.farm.vo.UserVO;

public interface UserService extends IService<User> {

    /** 注册买家或农户账号。 */
    void register(RegisterDTO dto);

    /** 登录并签发 token。 */
    LoginVO login(LoginDTO dto);

    /** 查询当前用户信息。 */
    UserVO getInfo(Integer userId);

    /** 修改昵称、手机号和头像。 */
    void updateInfo(Integer userId, UpdateInfoDTO dto);

    /** 修改密码，需校验原密码。 */
    void updatePassword(Integer userId, UpdatePasswordDTO dto);

    /** 管理员分页查询用户。 */
    PageResult<UserVO> adminList(Integer pageNum, Integer pageSize, String role, String keyword);

    /** 管理员封禁或解封用户。 */
    void updateStatus(Integer adminId, Integer userId, Integer status);
}
