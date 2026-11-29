package com.example.farm.common;

import lombok.Getter;

/**
 * 业务异常：由业务代码主动抛出，交由全局异常处理器转换为统一返回。
 */
@Getter
public class BusinessException extends RuntimeException {
    private final Integer code;

    /** 仅传提示消息的业务异常，业务码固定为 500。 */
    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.ERROR.getCode();
    }

    /** 按统一错误码枚举创建业务异常。 */
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMsg());
        this.code = resultCode.getCode();
    }

    /** 指定业务码与提示消息创建业务异常。 */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
