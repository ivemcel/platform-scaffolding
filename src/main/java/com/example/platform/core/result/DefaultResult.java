package com.example.platform.core.result;

import com.example.platform.core.enums.ResponseCodeEnum;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.io.Serializable;



@Data
@JsonInclude(JsonInclude.Include.NON_NULL) // 保证json序列化的时候，如果属性为null，key也就一起消失
public class DefaultResult<E> implements Serializable {

    private static final long serialVersionUID = -8899411550892526192L;

    private static final String SUCCESS_STATUS = "success";
    private static final String FAILURE_STATUS = "failure";

    protected Integer code;
    protected String msg;
    protected String status;
    protected E data;

    public static <E> DefaultResult<E> success(Integer code, String msg, E data){
        DefaultResult<E> result = new DefaultResult<>();
        result.setStatus(SUCCESS_STATUS);
        result.setCode(code);
        result.setMsg(msg);
        result.setData(data);
        return result;
    }

    public static <E> DefaultResult<E> success(){
        return success(ResponseCodeEnum.SUCCESS.getCode(), ResponseCodeEnum.SUCCESS.getMsg(),  null);
    }

    public static <E> DefaultResult<E> success(E data){
        return success(ResponseCodeEnum.SUCCESS.getCode(), ResponseCodeEnum.SUCCESS.getMsg(),  data);
    }

    public static <E> DefaultResult<E> failure(String msg){
        DefaultResult<E> result = new DefaultResult<>();
        result.setStatus(FAILURE_STATUS);
        result.setMsg(msg);
        return result;
    }

    public static <E> DefaultResult<E> failure(Integer code, String msg){
        DefaultResult<E> result = new DefaultResult<>();
        result.setStatus(FAILURE_STATUS);
        result.setCode(code);
        result.setMsg(msg);
        return result;
    }


    public static <E> DefaultResult<E> failure(ResponseCodeEnum codeEnum){
        return failure(codeEnum.getCode(), codeEnum.getMsg());
    }

    public static <E> DefaultResult<E> failure(ResponseCodeEnum codeEnum, String msg){
        return failure(codeEnum.getCode(), codeEnum.getMsg() + "\t" + msg);
    }

}
