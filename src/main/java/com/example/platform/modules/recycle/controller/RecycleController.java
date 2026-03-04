package com.example.platform.modules.recycle.controller;

import com.example.platform.core.constants.BaseConstant;
import com.example.platform.core.result.Result;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.core.utils.UserIdUtil;
import com.example.platform.modules.file.entity.vo.UserFileVO;
import com.example.platform.modules.recycle.dto.DeleteDTO;
import com.example.platform.modules.recycle.dto.QueryRecycleFileListDTO;
import com.example.platform.modules.recycle.dto.RestoreDTO;
import com.example.platform.modules.recycle.request.DeleteRequest;
import com.example.platform.modules.recycle.request.RestoreRequest;
import com.example.platform.modules.recycle.service.RecycleService;
import com.google.common.base.Splitter;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 回收站模块控制器
 */
@RestController
@Api(tags = "回收站模块")
@Validated
public class RecycleController {

    @Autowired
    private RecycleService recycleService;

    @ApiOperation(
            value = "获取回收站文件列表",
            notes = "该接口提供了获取回收站文件列表的功能",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("recycles")
    public Result<List<UserFileVO>> recycles() {
        QueryRecycleFileListDTO context = new QueryRecycleFileListDTO();
        context.setUserId(UserIdUtil.get());
        List<UserFileVO> result = recycleService.recycles(context);
        return Result.success(result);
    }

    @ApiOperation(
            value = "删除的文件批量还原",
            notes = "该接口提供了删除的文件批量还原的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PutMapping("recycle/restore")
    public Result<Void> restore(@Validated @RequestBody RestoreRequest restoreRequest) {
        RestoreDTO context = new RestoreDTO();
        context.setUserId(UserIdUtil.get());

        String fileIds = restoreRequest.getFileIds();
        List<Long> fileIdList = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileIds).stream().map(IdUtil::decrypt).collect(Collectors.toList());
        context.setFileIdList(fileIdList);

        recycleService.restore(context);
        return Result.success();
    }

    @ApiOperation(
            value = "删除的文件批量彻底删除",
            notes = "该接口提供了删除的文件批量彻底删除的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @DeleteMapping("recycle")
    public Result<Void> delete(@Validated @RequestBody DeleteRequest deleteRequest) {
        DeleteDTO context = new DeleteDTO();
        context.setUserId(UserIdUtil.get());

        String fileIds = deleteRequest.getFileIds();
        List<Long> fileIdList = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileIds).stream().map(IdUtil::decrypt).collect(Collectors.toList());
        context.setFileIdList(fileIdList);

        recycleService.delete(context);
        return Result.success();
    }

}
