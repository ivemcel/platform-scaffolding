package com.example.platform.modules.file.converter;

import com.example.platform.core.storage.core.context.StoreFileChunkDTO;
import com.example.platform.modules.file.entity.dos.UserFile;
import com.example.platform.modules.file.entity.dto.*;
import com.example.platform.modules.file.entity.request.*;
import com.example.platform.modules.file.entity.vo.FolderTreeNodeVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 文件模块实体转化工具类
 */
@Mapper(componentModel = "spring")
public interface FileConverter {

    @Mapping(target = "parentId", expression = "java(com.example.platform.core.utils.IdUtil.decrypt(createFolderRequest.getParentId()))")
    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    CreateFolderDTO createFolderRequest2CreateFolderDTO(CreateFolderRequest createFolderRequest);

    @Mapping(target = "fileId", expression = "java(com.example.platform.core.utils.IdUtil.decrypt(updateFileNameRequest.getFileId()))")
    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    UpdateFileNameDTO updateFileNameRequest2UpdateFileNameDTO(UpdateFileNameRequest updateFileNameRequest);

    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    DeleteFileDTO deleteFileRequest2DeleteFileDTO(DeleteFileRequest deleteFileRequest);

    @Mapping(target = "parentId", expression = "java(com.example.platform.core.utils.IdUtil.decrypt(secUploadFileRequest.getParentId()))")
    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    SecUploadFileDTO secUploadFileRequest2SecUploadFileDTO(SecUploadFileRequest secUploadFileRequest);

    @Mapping(target = "parentId", expression = "java(com.example.platform.core.utils.IdUtil.decrypt(fileUploadRequest.getParentId()))")
    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    FileUploadDTO fileUploadRequest2FileUploadDTO(FileUploadRequest fileUploadRequest);

    @Mapping(target = "record", ignore = true)
    FileSaveDTO fileUploadDTO2FileSaveDTO(FileUploadDTO context);

    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    FileChunkUploadDTO fileChunkUploadRequest2FileChunkUploadDTO(FileChunkUploadRequest fileChunkUploadRequest);

    FileChunkSaveDTO fileChunkUploadDTO2FileChunkSaveDTO(FileChunkUploadDTO fileChunkUploadDTO);

    @Mapping(target = "filePath", ignore = true)
    StoreFileChunkDTO fileChunkSaveDTO2StoreFileChunkContext(FileChunkSaveDTO context);

    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    QueryUploadedChunksDTO queryUploadedChunksRequest2QueryUploadedChunksDTO(QueryUploadedChunksRequest queryUploadedChunksRequest);

    @Mapping(target = "userId", expression = "java(com.example.platform.core.utils.UserIdUtil.get())")
    @Mapping(target = "parentId", expression = "java(com.example.platform.core.utils.IdUtil.decrypt(fileChunkMergeRequest.getParentId()))")
    FileChunkMergeDTO fileChunkMergeRequest2FileChunkMergeDTO(FileChunkMergeRequest fileChunkMergeRequest);

    FileChunkMergeAndSaveDTO fileChunkMergeDTO2FileChunkMergeAndSaveDTO(FileChunkMergeDTO context);

    @Mapping(target = "label", source = "record.filename")
    @Mapping(target = "id", source = "record.fileId")
    @Mapping(target = "children", expression = "java(com.google.common.collect.Lists.newArrayList())")
    FolderTreeNodeVO userFile2FolderTreeNodeVO(UserFile record);
}
