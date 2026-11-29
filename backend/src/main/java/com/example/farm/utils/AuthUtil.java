package com.example.farm.utils;

import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.context.LoginUserContext;

public class AuthUtil {

    /** 校验已登录，未登录抛 401。 */
    public static void checkLogin() {
        if (LoginUserContext.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
    }

    /** 校验管理员角色，不满足抛 403。 */
    public static void checkAdmin() {
        checkLogin();
        if (!"admin".equals(LoginUserContext.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    /** 校验农户角色，不满足抛 403。 */
    public static void checkFarmer() {
        checkLogin();
        if (!"farmer".equals(LoginUserContext.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    /** 校验买家角色，不满足抛 403。 */
    public static void checkBuyer() {
        checkLogin();
        if (!"buyer".equals(LoginUserContext.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }
}
