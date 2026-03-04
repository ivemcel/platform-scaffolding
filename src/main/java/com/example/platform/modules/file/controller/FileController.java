package com.example.platform.modules.file.controller;

import com.example.platform.core.constants.BaseConstant;
import com.example.platform.core.result.Result;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.modules.file.constants.FileConstant;
import com.example.platform.modules.file.converter.FileConverter;
import com.example.platform.modules.file.entity.dto.*;
import com.example.platform.modules.file.entity.request.*;
import com.example.platform.modules.file.entity.vo.*;
import com.example.platform.modules.file.enums.DelFlagEnum;
import com.example.platform.modules.file.service.UserFileService;
import com.example.platform.core.utils.UserIdUtil;
import com.google.common.base.Splitter;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import javax.validation.constraints.NotBlank;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 文件模块控制器
 */
@RestController
@Validated
@Api(tags = "文件模块")
public class FileController {

    @Autowired
    private UserFileService userFileService;

    @Autowired
    private FileConverter fileConverter;

    @ApiOperation(
            value = "查询文件列表",
            notes = "该接口提供了用户插叙某文件夹下面某些文件类型的文件列表的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("/files")
    public Result<List<UserFileVO>> list(@NotBlank(message = "父文件夹ID不能为空") @RequestParam(value = "parentId", required = false) String parentId,
                                        @RequestParam(value = "fileTypes", required = false, defaultValue = FileConstant.ALL_FILE_TYPE) String fileTypes) {
        Long realParentId = -1L;
        if (!FileConstant.ALL_FILE_TYPE.equals(parentId)) {
            realParentId = IdUtil.decrypt(parentId);
        }

        List<Integer> fileTypeArray = null;

        if (!Objects.equals(FileConstant.ALL_FILE_TYPE, fileTypes)) {
            fileTypeArray = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileTypes).stream().map(Integer::valueOf).collect(Collectors.toList());
        }

        QueryFileListDTO context = new QueryFileListDTO();
        context.setParentId(realParentId);
        context.setFileTypeArray(fileTypeArray);
        context.setUserId(UserIdUtil.get());
        context.setDelFlag(DelFlagEnum.NO.getCode());

        List<UserFileVO> result = userFileService.getFileList(context);
        return Result.success(result);
    }

    @ApiOperation(
            value = "创建文件夹",
            notes = "该接口提供了创建文件夹的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("/file/folder")
    public Result<String> createFolder(@Validated @RequestBody CreateFolderRequest createFolderPO) {
        CreateFolderDTO context = fileConverter.createFolderRequest2CreateFolderDTO(createFolderPO);
        Long fileId = userFileService.createFolder(context);
        return Result.success(IdUtil.encrypt(fileId));
    }

    @ApiOperation(
            value = "文件重命名",
            notes = "该接口提供了文件重命名的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PutMapping("/file")
    public Result<Void> updateFileName(@Validated @RequestBody UpdateFileNameRequest updateFileNameRequest) {
        UpdateFileNameDTO context = fileConverter.updateFileNameRequest2UpdateFileNameDTO(updateFileNameRequest);
        userFileService.updateFileName(context);
        return Result.success();
    }

    @ApiOperation(
            value = "批量删除文件",
            notes = "该接口提供了批量删除文件的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @DeleteMapping("/file")
    public Result<Void> deleteFile(@Validated @RequestBody DeleteFileRequest deleteFileRequest) {
        DeleteFileDTO context = fileConverter.deleteFileRequest2DeleteFileDTO(deleteFileRequest);

        String fileIds = deleteFileRequest.getFileIds();
        List<Long> fileIdList = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileIds).stream().map(IdUtil::decrypt).collect(Collectors.toList());

        context.setFileIdList(fileIdList);
        userFileService.deleteFile(context);
        return Result.success();
    }

    @ApiOperation(
            value = "文件秒传",
            notes = "该接口提供了文件秒传的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("file/sec-upload")
    public Result<Void> secUpload(@Validated @RequestBody SecUploadFileRequest secUploadFileRequest) {
        SecUploadFileDTO context = fileConverter.secUploadFileRequest2SecUploadFileDTO(secUploadFileRequest);
        boolean result = userFileService.secUpload(context);
        if (result) {
            return Result.success();
        }
        return Result.fail("文件唯一标识不存在，请手动执行文件上传");
    }

    @ApiOperation(
            value = "单文件上传",
            notes = "该接口提供了单文件上传的功能",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("file/upload")
    public Result<Void> upload(@Validated FileUploadRequest fileUploadRequest) {
        FileUploadDTO context = fileConverter.fileUploadRequest2FileUploadDTO(fileUploadRequest);
        userFileService.upload(context);
        return Result.success();
    }

    @ApiOperation(
            value = "文件分片上传",
            notes = "该接口提供了文件分片上传的功能",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("file/chunk-upload")
    public Result<FileChunkUploadVO> chunkUpload(@Validated FileChunkUploadRequest fileChunkUploadRequest) {
        FileChunkUploadDTO context = fileConverter.fileChunkUploadRequest2FileChunkUploadDTO(fileChunkUploadRequest);
        FileChunkUploadVO vo = userFileService.chunkUpload(context);
        return Result.success(vo);
    }


    @ApiOperation(
            value = "查询已经上传的文件分片列表",
            notes = "该接口提供了查询已经上传的文件分片列表的功能",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("file/chunk-upload")
    public Result<UploadedChunksVO> getUploadedChunks(@Validated QueryUploadedChunksRequest queryUploadedChunksRequest) {
        QueryUploadedChunksDTO context = fileConverter.queryUploadedChunksRequest2QueryUploadedChunksDTO(queryUploadedChunksRequest);
        UploadedChunksVO vo = userFileService.getUploadedChunks(context);
        return Result.success(vo);
    }

    @ApiOperation(
            value = "文件分片合并",
            notes = "该接口提供了文件分片合并的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("file/merge")
    public Result<Void> mergeFile(@Validated @RequestBody FileChunkMergeRequest fileChunkMergeRequest) {
        FileChunkMergeDTO fileChunkMergeDTO = fileConverter.fileChunkMergeRequest2FileChunkMergeDTO(fileChunkMergeRequest);
        userFileService.mergeFile(fileChunkMergeDTO);
        return Result.success();
    }

    @ApiOperation(
            value = "文件下载",
            notes = "该接口提供了文件下载的功能",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_OCTET_STREAM_VALUE
    )
    @GetMapping("file/download")
    public void download(@NotBlank(message = "文件ID不能为空") @RequestParam(value = "fileId", required = false) String fileId,
                         HttpServletResponse response) {
        FileDownloadDTO context = new FileDownloadDTO();
        context.setFileId(IdUtil.decrypt(fileId));
        context.setResponse(response);
        context.setUserId(UserIdUtil.get());
        userFileService.download(context);
    }

    @ApiOperation(
            value = "文件预览",
            notes = "该接口提供了文件预览的功能",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_OCTET_STREAM_VALUE
    )
    @GetMapping("file/preview")
    public void preview(@NotBlank(message = "文件ID不能为空") @RequestParam(value = "fileId", required = false) String fileId,
                        HttpServletResponse response) {
        FilePreviewDTO context = new FilePreviewDTO();
        context.setFileId(IdUtil.decrypt(fileId));
        context.setResponse(response);
        context.setUserId(UserIdUtil.get());
        userFileService.preview(context);
    }

    @ApiOperation(
            value = "查询文件夹树",
            notes = "该接口提供了查询文件夹树的功能",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("file/folder/tree")
    public Result<List<FolderTreeNodeVO>> getFolderTree() {
        QueryFolderTreeDTO context = new QueryFolderTreeDTO();
        context.setUserId(UserIdUtil.get());
        List<FolderTreeNodeVO> result = userFileService.getFolderTree(context);
        return Result.success(result);
    }

    @ApiOperation(
            value = "文件转移",
            notes = "该接口提供了文件转移的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("file/transfer")
    public Result<Void> transfer(@Validated @RequestBody TransferFileRequest transferFilePO) {
        String fileIds = transferFilePO.getFileIds();
        String targetParentId = transferFilePO.getTargetParentId();
        List<Long> fileIdList = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileIds).stream().map(IdUtil::decrypt).collect(Collectors.toList());
        TransferFileDTO context = new TransferFileDTO();
        context.setFileIdList(fileIdList);
        context.setTargetParentId(IdUtil.decrypt(targetParentId));
        context.setUserId(UserIdUtil.get());
        userFileService.transfer(context);
        return Result.success();
    }

    @ApiOperation(
            value = "文件复制",
            notes = "该接口提供了文件复制的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("file/copy")
    public Result<Void> copy(@Validated @RequestBody CopyFileRequest copyFilePO) {
        String fileIds = copyFilePO.getFileIds();
        String targetParentId = copyFilePO.getTargetParentId();
        List<Long> fileIdList = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileIds).stream().map(IdUtil::decrypt).collect(Collectors.toList());
        CopyFileDTO context = new CopyFileDTO();
        context.setFileIdList(fileIdList);
        context.setTargetParentId(IdUtil.decrypt(targetParentId));
        context.setUserId(UserIdUtil.get());
        userFileService.copy(context);
        return Result.success();
    }


    @ApiOperation(
            value = "文件搜索",
            notes = "该接口提供了文件搜索的功能",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("file/search")
    public Result<List<FileSearchResultVO>> search(@Validated FileSearchRequest fileSearchPO) {
        FileSearchDTO context = new FileSearchDTO();
        context.setKeyword(fileSearchPO.getKeyword());
        context.setUserId(UserIdUtil.get());
        String fileTypes = fileSearchPO.getFileTypes();
        if (StringUtils.isNotBlank(fileTypes) && !Objects.equals(FileConstant.ALL_FILE_TYPE, fileTypes)) {
            List<Integer> fileTypeArray = Splitter.on(BaseConstant.COMMON_SEPARATOR).splitToList(fileTypes).stream().map(Integer::valueOf).collect(Collectors.toList());
            context.setFileTypeArray(fileTypeArray);
        }
        List<FileSearchResultVO> result = userFileService.search(context);
        return Result.success(result);
    }

    @ApiOperation(
            value = "查询面包屑列表",
            notes = "该接口提供了查询面包屑列表的功能",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("file/breadcrumbs")
    public Result<List<BreadcrumbVO>> getBreadcrumbs(@NotBlank(message = "文件ID不能为空") @RequestParam(value = "fileId", required = false) String fileId) {
        QueryBreadcrumbsDTO context = new QueryBreadcrumbsDTO();
        context.setFileId(IdUtil.decrypt(fileId));
        context.setUserId(UserIdUtil.get());
        List<BreadcrumbVO> result = userFileService.getBreadcrumbs(context);
        return Result.success(result);
    }


}
