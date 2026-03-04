package com.example.platform.modules.file.service;

import com.example.platform.modules.file.entity.dos.FileChunk;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.platform.modules.file.entity.dto.FileChunkSaveDTO;;

public interface FileChunkService extends IService<FileChunk>{

    void saveChunkFile(FileChunkSaveDTO context);
}
