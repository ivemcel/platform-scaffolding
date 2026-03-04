package com.example.platform.core.result;

import com.example.platform.core.enums.ResponseCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;



@EqualsAndHashCode(callSuper = true)
@Data
public class PageResult<E> extends DefaultResult<List<E>> {
    private static final long serialVersionUID = 7103577191111948681L;

    private static final String SUCCESS_STATUS = "success";
    private static final String FAILURE_STATUS = "failure";

    private boolean next;
    private long pageIndex;
    private int pageSize;
    private long count;

    public static <E> PageResult<E> ofSuccess(List<E> data, long totalCount, long pageIndex, int pageSize){
        PageResult<E> result = new PageResult<>();
        result.setStatus(SUCCESS_STATUS);
        result.setData(data);
        result.setPageIndex(pageIndex);
        result.setPageSize(pageSize);
        result.setCount(totalCount);
        long count = pageIndex * pageSize;
        result.setNext(count < totalCount);
        return  result;
    }

    public static <E> PageResult<E> ofFailure(ResponseCodeEnum errorCodeEnum){
        PageResult<E> result = new PageResult<>();
        result.setStatus(FAILURE_STATUS);
        result.setCode(errorCodeEnum.getCode());
        result.setMsg(errorCodeEnum.getMsg());
        return result;
    }



}
