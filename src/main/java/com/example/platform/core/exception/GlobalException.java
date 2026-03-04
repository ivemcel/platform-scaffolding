package com.example.platform.core.exception;

import com.example.platform.core.enums.ResponseCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 异常基类
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GlobalException extends RuntimeException {
    private Integer code;
    private String msg;

    public GlobalException(ResponseCodeEnum codeEnum) {
        super(codeEnum.getMsg());
        this.code = codeEnum.getCode();
        this.msg = codeEnum.getMsg();
    }

    public GlobalException(Integer code, String message) {
        super(message);
        this.code = code;
        this.msg = message;
    }

    public GlobalException(String message) {
        super(message);
        this.msg = message;
    }
}
