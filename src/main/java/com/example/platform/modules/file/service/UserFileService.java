package com.example.platform.modules.file.service;

import com.example.platform.modules.file.entity.dos.UserFile;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.platform.modules.file.entity.dto.*;
import com.example.platform.modules.file.entity.vo.*;

import java.util.List;

public interface UserFileService extends IService<UserFile>{

    /**
     * 创建文件夹信息
     *
     * @param createFolderDTO
     * @return
     */
    Long createFolder(CreateFolderDTO createFolderDTO);

    UserFile getUserRootFile(Long userId);

    List<UserFileVO> getFileList(QueryFileListDTO queryFileListDTO);

    void updateFileName(UpdateFileNameDTO updateFileNameDTO);

    void deleteFile(DeleteFileDTO deleteFileDTO);

    boolean secUpload(SecUploadFileDTO secUploadFileDTO);

    void upload(FileUploadDTO fileUploadDTO);

    FileChunkUploadVO chunkUpload(FileChunkUploadDTO context);

    UploadedChunksVO getUploadedChunks(QueryUploadedChunksDTO context);

    void mergeFile(FileChunkMergeDTO fileChunkMergeDTO);

    void download(FileDownloadDTO context);

    void preview(FilePreviewDTO context);

    List<FolderTreeNodeVO> getFolderTree(QueryFolderTreeDTO context);

    void transfer(TransferFileDTO context);

    void copy(CopyFileDTO context);

    List<FileSearchResultVO> search(FileSearchDTO context);

    List<BreadcrumbVO> getBreadcrumbs(QueryBreadcrumbsDTO context);

    List<UserFile> findAllFileRecords(List<UserFile> records);

    List<UserFile> findAllFileRecordsByFileIdList(List<Long> fileIdList);
}
