package com.example.farm.interceptor;

import cn.hutool.core.convert.Convert;
import cn.hutool.jwt.JWT;
import com.example.farm.common.Result;
import com.example.farm.common.ResultCode;
import com.example.farm.context.LoginUserContext;
import com.example.farm.entity.User;
import com.example.farm.mapper.UserMapper;
import com.example.farm.utils.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Resource
    private UserMapper userMapper;

    @Resource
    private JwtUtil jwtUtil;

    /** 请求进入 Controller 前校验 token 与用户状态，并写入登录上下文。 */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 2. 取 token
        String token = request.getHeader("token");
        if (token == null || token.isEmpty() || !jwtUtil.verify(token)) {
            writeError(response, ResultCode.UNAUTHORIZED);
            return false;
        }

        // 3. 解析 token
        JWT jwt = jwtUtil.parse(token);
        Integer userId = Convert.toInt(jwt.getPayload("userId"));
        if (userId == null) {
            writeError(response, ResultCode.UNAUTHORIZED);
            return false;
        }

        // 4. 查库校验用户是否存在、是否被封禁
        User user = userMapper.selectById(userId);
        if (user == null) {
            writeError(response, ResultCode.UNAUTHORIZED);
            return false;
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            // 封禁账号的旧 token 也让前端能识别：msg 含“封禁”，前端会清登录态并跳登录
            writeError(response, ResultCode.FORBIDDEN.getCode(), "账号已被封禁，请联系管理员");
            return false;
        }

        // 5. 放入 ThreadLocal
        LoginUserContext.setUserId(user.getId());
        LoginUserContext.setRole(user.getRole());
        return true;
    }

    /** 请求结束后清理 ThreadLocal，避免线程复用时残留登录态。 */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginUserContext.clear();
    }

    /** 按统一错误码向响应写入 JSON 错误体。 */
    private void writeError(HttpServletResponse response, ResultCode resultCode) throws Exception {
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(Result.error(resultCode)));
    }

    /** 按自定义业务码与提示向响应写入 JSON 错误体。 */
    private void writeError(HttpServletResponse response, Integer code, String msg) throws Exception {
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(Result.error(code, msg)));
    }
}
