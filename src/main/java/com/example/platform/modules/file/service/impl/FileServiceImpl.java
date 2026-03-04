package com.example.platform.modules.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.storage.core.StorageEngine;
import com.example.platform.core.storage.core.context.DeleteFileDTO;
import com.example.platform.core.storage.core.context.MergeFileDTO;
import com.example.platform.core.storage.core.context.StoreFileDTO;
import com.example.platform.core.utils.FileUtil;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.modules.file.entity.dos.FileChunk;
import com.example.platform.modules.file.entity.dto.FileChunkMergeAndSaveDTO;
import com.example.platform.modules.file.entity.dto.FileSaveDTO;
import com.example.platform.modules.file.entity.dto.QueryRealFileListDTO;
import com.example.platform.modules.file.service.FileChunkService;
import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.platform.modules.file.entity.dos.File;
import com.example.platform.modules.file.mapper.FileMapper;
import com.example.platform.modules.file.service.FileService;
@Service
public class FileServiceImpl extends ServiceImpl<FileMapper, File> implements FileService{

    @Autowired
    private StorageEngine storageEngine;

    @Autowired
    private FileChunkService fileChunkService;


    /**
     * 根据条件查询用户的实际文件列表
     *
     * @param context
     * @return
     */
    @Override
    public List<File> getFileList(QueryRealFileListDTO context) {
        Long userId = context.getUserId();
        String identifier = context.getIdentifier();
        LambdaQueryWrapper<File> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Objects.nonNull(userId), File::getCreateUser, userId);
        queryWrapper.eq(StringUtils.isNotBlank(identifier), File::getIdentifier, identifier);
        return list(queryWrapper);
    }

    /**
     * 上传单文件并保存实体记录
     * <p>
     * 1、上传单文件
     * 2、保存实体记录
     *
     * @param context
     */
    @Override
    public void saveFile(FileSaveDTO context) {
        storeMultipartFile(context);
        File record = doSaveFile(context.getFilename(),
                context.getFilePath(),
                context.getTotalSize(),
                context.getIdentifier(),
                context.getUserId());
        context.setRecord(record);
    }

    /**
     * 合并物理文件并保存物理文件记录
     * <p>
     * 1、委托文件存储引擎合并文件分片
     * 2、保存物理文件记录
     *
     * @param context
     */
    @Override
    public void mergeFileChunkAndSaveFile(FileChunkMergeAndSaveDTO context) {
        doMergeFileChunk(context);
        File record = doSaveFile(context.getFilename(), context.getRealPath(), context.getTotalSize(), context.getIdentifier(), context.getUserId());
        context.setRecord(record);
    }

    /**
     * 委托文件存储引擎合并文件分片
     * <p>
     * 1、查询文件分片的记录
     * 2、根据文件分片的记录去合并物理文件
     * 3、删除文件分片记录
     * 4、封装合并文件的真实存储路径到上下文信息中
     *
     * @param context
     */
    private void doMergeFileChunk(FileChunkMergeAndSaveDTO context) {
        QueryWrapper<FileChunk> queryWrapper = Wrappers.query();
        queryWrapper.eq("identifier", context.getIdentifier());
        queryWrapper.eq("create_user", context.getUserId());
        queryWrapper.ge("expiration_time", new Date());
        List<FileChunk> chunkRecoredList = fileChunkService.list(queryWrapper);
        if (CollectionUtils.isEmpty(chunkRecoredList)) {
            throw new GlobalException("该文件未找到分片记录");
        }
        List<String> realPathList = chunkRecoredList.stream()
                .sorted(Comparator.comparing(FileChunk::getChunkNumber))
                .map(FileChunk::getFilePath)
                .collect(Collectors.toList());

        try {
            MergeFileDTO mergeFileContext = new MergeFileDTO();
            mergeFileContext.setFilename(context.getFilename());
            mergeFileContext.setIdentifier(context.getIdentifier());
            mergeFileContext.setUserId(context.getUserId());
            mergeFileContext.setFilePathList(realPathList);
            storageEngine.mergeFile(mergeFileContext);
            context.setRealPath(mergeFileContext.getFilePath());
        } catch (IOException e) {
            e.printStackTrace();
            throw new GlobalException("文件分片合并失败");
        }

        List<Long> fileChunkRecordIdList = chunkRecoredList.stream().map(FileChunk::getId).collect(Collectors.toList());
        fileChunkService.removeByIds(fileChunkRecordIdList);
    }

    /**
     * 上传单文件
     * 该方法委托文件存储引擎实现
     *
     * @param context
     */
    private void storeMultipartFile(FileSaveDTO context) {
        try {
            StoreFileDTO storeFileContext = new StoreFileDTO();
            storeFileContext.setInputStream(context.getFile().getInputStream());
            storeFileContext.setFileName(context.getFilename());
            storeFileContext.setTotalSize(context.getTotalSize());
            storageEngine.store(storeFileContext);
            context.setFilePath(storeFileContext.getFilePath());
        } catch (IOException e) {
            e.printStackTrace();
            throw new GlobalException("文件上传失败");
        }
    }

    /**
     * 保存实体文件记录
     *
     * @param filename
     * @param realPath
     * @param totalSize
     * @param identifier
     * @param userId
     * @return
     */
    private File doSaveFile(String filename, String realPath, Long totalSize, String identifier, Long userId) {
        File record = assembleRPanFile(filename, realPath, totalSize, identifier, userId);
        if (!save(record)) {
            try {
                DeleteFileDTO deleteFileContext = new DeleteFileDTO();
                deleteFileContext.setFilePathList(Lists.newArrayList(realPath));
                storageEngine.delete(deleteFileContext);
            } catch (IOException e) {
                e.printStackTrace();
                // TODO
                //ErrorLogEvent errorLogEvent = new ErrorLogEvent("文件物理删除失败，请执行手动删除！文件路径: " + realPath, userId);
                //producer.sendMessage(EventChannels.ERROR_LOG_OUTPUT, errorLogEvent);
            }
        }
        return record;
    }

    /**
     * 拼装文件实体对象
     *
     * @param filename
     * @param filePath
     * @param totalSize
     * @param identifier
     * @param userId
     * @return
     */
    private File assembleRPanFile(String filename, String filePath, Long totalSize, String identifier, Long userId) {
        File record = new File();

        record.setId(IdUtil.get());
        record.setFilename(filename);
        record.setFilePath(filePath);
        record.setFileSize(String.valueOf(totalSize));
        record.setFileSizeDesc(FileUtil.byteCountToDisplaySize(totalSize));
        record.setFileSuffix(FileUtil.getFileSuffix(filename));
        record.setFilePreviewContentType(FileUtil.getContentType(filePath));
        record.setIdentifier(identifier);
        record.setCreateUser(userId);
        record.setCreateTime(new Date());

        return record;
    }
}
