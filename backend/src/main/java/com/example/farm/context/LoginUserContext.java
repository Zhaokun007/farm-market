package com.example.farm.context;

/**
 * 当前登录用户上下文：基于 ThreadLocal，拦截器 preHandle 写入、afterCompletion 清理。
 */
public class LoginUserContext {
    private static final ThreadLocal<Integer> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();

    /** 写入当前请求的用户 id。 */
    public static void setUserId(Integer userId) {
        USER_ID.set(userId);
    }

    /** 读取当前请求的用户 id，未登录时为 null。 */
    public static Integer getUserId() {
        return USER_ID.get();
    }

    /** 写入当前请求的角色标识。 */
    public static void setRole(String role) {
        ROLE.set(role);
    }

    /** 读取当前请求的角色标识。 */
    public static String getRole() {
        return ROLE.get();
    }

    /** 请求结束时清理 ThreadLocal，防止线程复用造成登录态串号。 */
    public static void clear() {
        USER_ID.remove();
        ROLE.remove();
    }
}
