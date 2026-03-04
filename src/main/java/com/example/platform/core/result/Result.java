package com.example.platform.core.result;

import com.alibaba.fastjson.annotation.JSONField;
import com.example.platform.core.enums.ResponseCodeEnum;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

import java.io.Serializable;
import java.util.Objects;

/**
 * 公用返回对象
 */
// 保证json序列化的时候，如果属性为null，key也就一起消失
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
public class Result<T> implements Serializable {

    /**
     * 状态码
     */
    private Integer code;

    /**
     * 状态说明文案
     */
    private String message;

    /**
     * 返回承载
     */
    private T data;

    private Result(Integer code) {
        this.code = code;
    }

    private Result(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    private Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    @JsonIgnore
    @JSONField(serialize = false)
    public boolean isSuccess() {
        return Objects.equals(this.code, ResponseCodeEnum.SUCCESS.getCode());
    }

    public static <T> Result<T> success() {
        return new Result<>(ResponseCodeEnum.SUCCESS.getCode());
    }

//    public static <T> Result<T> success(String message) {
//        return new Result<T>(ResponseCodeEnum.SUCCESS.getCode(), message);
//    }

    public static <T> Result<T> success(T data) {
        return new Result<T>(ResponseCodeEnum.SUCCESS.getCode(), ResponseCodeEnum.SUCCESS.getMsg(), data);
    }

    public static <T> Result<T> fail() {
        return new Result<T>(ResponseCodeEnum.ERROR.getCode());
    }

    public static <T> Result<T> fail(String message) {
        return new Result<T>(ResponseCodeEnum.ERROR.getCode(), message);
    }

    public static <T> Result<T> fail(Integer code, String message) {
        return new Result<>(code, message);
    }

    public static <T> Result<T> fail(ResponseCodeEnum responseCode) {
        return new Result<T>(responseCode.getCode(), responseCode.getMsg());
    }

}
