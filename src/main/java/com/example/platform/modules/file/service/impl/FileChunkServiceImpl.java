package com.example.platform.modules.file.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.platform.core.constants.BaseConstant;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.lock.core.annotation.Lock;
import com.example.platform.core.storage.core.StorageEngine;
import com.example.platform.core.storage.core.context.StoreFileChunkDTO;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.modules.file.converter.FileConverter;
import com.example.platform.modules.file.entity.dto.FileChunkSaveDTO;
import com.example.platform.modules.file.enums.MergeFlagEnum;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.util.Date;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.platform.modules.file.mapper.FileChunkMapper;
import com.example.platform.modules.file.entity.dos.FileChunk;
import com.example.platform.modules.file.service.FileChunkService;
@Service
public class FileChunkServiceImpl extends ServiceImpl<FileChunkMapper, FileChunk> implements FileChunkService{

    private static final Integer chunkFileExpirationDays = BaseConstant.ONE_INT;


    @Autowired
    private FileConverter fileConverter;

    @Autowired
    private StorageEngine storageEngine;


    /**
     * 文件分片保存
     * <p>
     * 1、保存文件分片和记录
     * 2、判断文件分片是否全部上传完成
     *
     * @param context
     */
    @Lock(name = "saveChunkFileLock", keys = {"#context.userId", "#context.identifier"}, expireSecond = 10L)
    @Override
    public void saveChunkFile(FileChunkSaveDTO context) {
        doSaveChunkFile(context);
        doJudgeMergeFile(context);
    }

    /**
     * 判断是否所有的分片均没上传完成
     *
     * @param context
     */
    private void doJudgeMergeFile(FileChunkSaveDTO context) {
        QueryWrapper queryWrapper = Wrappers.query();
        queryWrapper.eq("identifier", context.getIdentifier());
        queryWrapper.eq("create_user", context.getUserId());
        int count = (int) count(queryWrapper);
        if (count == context.getTotalChunks().intValue()) {
            context.setMergeFlagEnum(MergeFlagEnum.READY);
        }
    }

    /**
     * 执行文件分片上传保存的操作
     * <p>
     * 1、委托文件存储引擎存储文件分片
     * 2、保存文件分片记录
     *
     * @param context
     */
    private void doSaveChunkFile(FileChunkSaveDTO context) {
        doStoreFileChunk(context);
        doSaveRecord(context);
    }

    /**
     * 保存文件分片记录
     *
     * @param context
     */
    private void doSaveRecord(FileChunkSaveDTO context) {
        FileChunk record = new FileChunk();
        record.setId(IdUtil.get());
        record.setIdentifier(context.getIdentifier());
        record.setFilePath(context.getFilePath());
        record.setChunkNumber(context.getChunkNumber());
        record.setExpirationTime(DateUtil.offsetDay(new Date(), chunkFileExpirationDays));
        record.setCreateUser(context.getUserId());
        record.setCreateTime(new Date());
        if (!save(record)) {
            throw new GlobalException("文件分片上传失败");
        }
    }

    /**
     * 委托文件存储引擎保存文件分片
     *
     * @param context
     */
    private void doStoreFileChunk(FileChunkSaveDTO context) {
        try {
            StoreFileChunkDTO storeFileChunkContext = fileConverter.fileChunkSaveDTO2StoreFileChunkContext(context);
            storeFileChunkContext.setInputStream(context.getFile().getInputStream());
            storageEngine.storeChunk(storeFileChunkContext);
            context.setFilePath(storeFileChunkContext.getFilePath());
        } catch (IOException e) {
            e.printStackTrace();
            throw new GlobalException("文件分片上传失败");
        }
    }

}
