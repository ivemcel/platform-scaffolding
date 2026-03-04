package com.example.platform.modules.file.service;

import com.example.platform.modules.file.entity.dos.File;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.platform.modules.file.entity.dto.FileChunkMergeAndSaveDTO;
import com.example.platform.modules.file.entity.dto.FileSaveDTO;
import com.example.platform.modules.file.entity.dto.QueryRealFileListDTO;

import java.util.List;

public interface FileService extends IService<File>{

    /**
     * 根据条件查询用户的实际文件列表
     *
     * @param context
     * @return
     */
    List<File> getFileList(QueryRealFileListDTO context);

    void saveFile(FileSaveDTO fileSaveDTO);

    void mergeFileChunkAndSaveFile(FileChunkMergeAndSaveDTO chunkMergeAndSaveDTO);
}
