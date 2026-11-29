package com.example.farm.common;

/**
 * 统一业务状态码。
 */
public enum ResultCode {
    SUCCESS(200, "操作成功"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    BAD_REQUEST(400, "请求参数错误"),
    NOT_FOUND(404, "资源不存在"),
    ERROR(500, "系统繁忙，请稍后再试");

    private final Integer code;
    private final String msg;

    ResultCode(Integer code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    /** 获取业务状态码。 */
    public Integer getCode() {
        return code;
    }

    /** 获取默认提示文案。 */
    public String getMsg() {
        return msg;
    }
}
