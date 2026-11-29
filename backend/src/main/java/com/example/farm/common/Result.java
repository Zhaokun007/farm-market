package com.example.farm.common;

import lombok.Data;

/**
 * 统一返回结构：code 表示业务状态，msg 给前端展示，data 放业务数据。
 */
@Data
public class Result<T> {
    private Integer code;
    private String msg;
    private T data;

    /** 私有构造：统一由下方静态工厂方法创建，保证返回结构一致。 */
    private Result(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    /** 成功且不返回业务数据。 */
    public static <T> Result<T> success() {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMsg(), null);
    }

    /** 成功并携带业务数据。 */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMsg(), data);
    }

    /** 按统一错误码返回错误。 */
    public static <T> Result<T> error(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMsg(), null);
    }

    /** 指定业务码与提示消息返回错误。 */
    public static <T> Result<T> error(Integer code, String msg) {
        return new Result<>(code, msg, null);
    }

    /** 仅指定提示消息，业务码默认 500。 */
    public static <T> Result<T> error(String msg) {
        return new Result<>(ResultCode.ERROR.getCode(), msg, null);
    }
}
