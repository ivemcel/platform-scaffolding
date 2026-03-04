package com.example.modules.file;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Assert;
import com.example.platform.PlatformApplication;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.modules.file.entity.dos.File;
import com.example.platform.modules.file.entity.dos.FileChunk;
import com.example.platform.modules.file.entity.dto.*;
import com.example.platform.modules.file.entity.vo.*;
import com.example.platform.modules.file.enums.DelFlagEnum;
import com.example.platform.modules.file.enums.MergeFlagEnum;
import com.example.platform.modules.file.service.FileChunkService;
import com.example.platform.modules.file.service.FileService;
import com.example.platform.modules.file.service.UserFileService;
import com.example.platform.modules.user.entity.dto.UserRegisterDTO;
import com.example.platform.modules.user.entity.vo.UserInfoVO;
import com.example.platform.modules.user.service.UserService;
import com.google.common.collect.Lists;
import lombok.AllArgsConstructor;
import org.apache.commons.collections.CollectionUtils;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Date;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * 文件模块单元测试类
 */
@RunWith(SpringJUnit4ClassRunner.class)
@SpringBootTest(classes = PlatformApplication.class)
@Transactional
//@Rollback(value = false) //@Transactional，@Rollback(false)，用来提交事务
public class FileTest {

    @Autowired
    private UserFileService userFileService;

    @Autowired
    private UserService userService;

    @Autowired
    private FileService fileService;

    @Autowired
    private FileChunkService fileChunkService;

    /**
     * 测试用户查询文件列表成功
     */
    @Test
    public void testQueryUserFileListSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        QueryFileListDTO context = new QueryFileListDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFileTypeArray(null);
        context.setDelFlag(DelFlagEnum.NO.getCode());

        List<UserFileVO> result = userFileService.getFileList(context);
        Assert.isTrue(CollectionUtils.isEmpty(result));
    }

    /**
     * 测试创建文件夹成功
     */
    @Test
    public void testCreateFolderSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);
    }

    /**
     * 测试文件重命名失败-文件ID无效
     */
    @Test(expected = GlobalException.class)
    public void testUpdateFilenameFailByWrongFileId() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        UpdateFileNameDTO updateFilenameContext = new UpdateFileNameDTO();
        updateFilenameContext.setFileId(fileId + 1);
        updateFilenameContext.setUserId(userId);
        updateFilenameContext.setNewFileName("folder-name-new");

        userFileService.updateFileName(updateFilenameContext);
    }

    /**
     * 测试当前用户ID无效
     */
    @Test(expected = GlobalException.class)
    public void testUpdateFilenameFailByWrongUserId() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        UpdateFileNameDTO updateFileNameDTO = new UpdateFileNameDTO();
        updateFileNameDTO.setFileId(fileId);
        updateFileNameDTO.setUserId(userId + 1);
        updateFileNameDTO.setNewFileName("folder-name-new");

        userFileService.updateFileName(updateFileNameDTO);
    }

    /**
     * 测试文件名称重复
     */
    @Test(expected = GlobalException.class)
    public void testUpdateFilenameFailByWrongFilename() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        UpdateFileNameDTO updateFileNameDTO = new UpdateFileNameDTO();
        updateFileNameDTO.setFileId(fileId);
        updateFileNameDTO.setUserId(userId);
        updateFileNameDTO.setNewFileName("folder-name");

        userFileService.updateFileName(updateFileNameDTO);
    }

    /**
     * 校验文件名称已被占用
     */
    @Test(expected = GlobalException.class)
    public void testUpdateFilenameFailByFilenameUnAvailable() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-1");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-2");

        fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        UpdateFileNameDTO updateFileNameDTO = new UpdateFileNameDTO();
        updateFileNameDTO.setFileId(fileId);
        updateFileNameDTO.setUserId(userId);
        updateFileNameDTO.setNewFileName("folder-name-1");

        userFileService.updateFileName(updateFileNameDTO);
    }

    /**
     * 测试更新文件名称成功
     */
    @Test
    public void testUpdateFilenameSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-old");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        UpdateFileNameDTO updateFilenameContext = new UpdateFileNameDTO();
        updateFilenameContext.setFileId(fileId);
        updateFilenameContext.setUserId(userId);
        updateFilenameContext.setNewFileName("folder-name-new");

        userFileService.updateFileName(updateFilenameContext);
    }

    /**
     * 校验文件删除失败-非法的文件ID
     */
    @Test(expected = GlobalException.class)
    public void testDeleteFileFailByWrongFileId() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-old");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        DeleteFileDTO deleteFileContext = new DeleteFileDTO();
        List<Long> fileIdList = Lists.newArrayList();
        fileIdList.add(fileId + 1);
        deleteFileContext.setFileIdList(fileIdList);
        deleteFileContext.setUserId(userId);

        userFileService.deleteFile(deleteFileContext);
    }

    /**
     * 校验文件删除失败-非法的用户ID
     */
    @Test(expected = GlobalException.class)
    public void testDeleteFileFailByWrongUserId() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-old");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        DeleteFileDTO deleteFileDTO = new DeleteFileDTO();
        List<Long> fileIdList = Lists.newArrayList();
        fileIdList.add(fileId);
        deleteFileDTO.setFileIdList(fileIdList);
        deleteFileDTO.setUserId(userId + 1);

        userFileService.deleteFile(deleteFileDTO);
    }

    /**
     * 校验用户删除文件成功
     */
    @Test
    public void testDeleteFileSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-old");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        DeleteFileDTO deleteFileContext = new DeleteFileDTO();
        List<Long> fileIdList = Lists.newArrayList();
        fileIdList.add(fileId);
        deleteFileContext.setFileIdList(fileIdList);
        deleteFileContext.setUserId(userId);

        userFileService.deleteFile(deleteFileContext);
    }


    /**
     * 用户注册
     *
     * @return 新用户的ID
     */
    private Long register() {
        UserRegisterDTO context = createUserRegisterContext();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);
        return register;
    }

    private final static String USERNAME = "imooc";
    private final static String PASSWORD = "123456789";
    private final static String QUESTION = "question";
    private final static String ANSWER = "answer";

    /**
     * 构建注册用户上下文信息
     *
     * @return
     */
    private UserRegisterDTO createUserRegisterContext() {
        UserRegisterDTO context = new UserRegisterDTO();
        context.setUserName(USERNAME);
        context.setPassword(PASSWORD);
        context.setQuestion(QUESTION);
        context.setAnswer(ANSWER);
        return context;
    }

    /**
     * 查询登录用户的基本信息
     *
     * @param userId
     * @return
     */
    private UserInfoVO info(Long userId) {
        UserInfoVO userInfoVO = userService.info(userId);
        Assert.notNull(userInfoVO);
        return userInfoVO;
    }

    /**
     * 校验秒传文件成功
     */
    @Test
    public void testSecUploadSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        String identifier = "123456789";

        File record = new File();
        record.setId(IdUtil.get());
        record.setFilename("filename");
        record.setFilePath("filePath");
        record.setFileSize("fileSize");
        record.setFileSizeDesc("fileSizeDesc");
        record.setFilePreviewContentType("");
        record.setIdentifier(identifier);
        record.setCreateUser(userId);
        record.setCreateTime(new Date());
        fileService.save(record);

        SecUploadFileDTO context = new SecUploadFileDTO();
        context.setIdentifier(identifier);
        context.setFilename("filename");
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);

        boolean result = userFileService.secUpload(context);
        Assert.isTrue(result);
    }

    /**
     * 校验秒传文件失败
     */
    @Test
    public void testSecUploadFail() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        String identifier = "123456789";

        File record = new File();
        record.setId(IdUtil.get());
        record.setFilename("fileName");
        record.setFilePath("filePath");
        record.setFileSize("fileSize");
        record.setFileSizeDesc("fileSizeDesc");
        record.setFilePreviewContentType("");
        record.setIdentifier(identifier);
        record.setCreateUser(userId);
        record.setCreateTime(new Date());
        fileService.save(record);

        SecUploadFileDTO context = new SecUploadFileDTO();
        context.setIdentifier(identifier + "_update");
        context.setFilename("fileName");
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);

        boolean result = userFileService.secUpload(context);
        Assert.isFalse(result);
    }

    /**
     * 测试单文件上传成功
     */
    @Test
    public void testUploadSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        FileUploadDTO context = new FileUploadDTO();
        MultipartFile file = genarateMultipartFile();
        context.setFile(file);
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setIdentifier("12345678");
        context.setTotalSize(file.getSize());
        context.setFilename(file.getOriginalFilename());
        userFileService.upload(context);

        QueryFileListDTO queryFileListContext = new QueryFileListDTO();
        queryFileListContext.setDelFlag(DelFlagEnum.NO.getCode());
        queryFileListContext.setUserId(userId);
        queryFileListContext.setParentId(userInfoVO.getRootFileId());
        List<UserFileVO> fileList = userFileService.getFileList(queryFileListContext);
        Assert.notEmpty(fileList);
        Assert.isTrue(fileList.size() == 1);
    }

    /**
     * 测试查询用户已上传的文件分片信息列表成功
     */
    @Test
    public void testQueryUploadedChunksSuccess() {
        Long userId = register();

        String identifier = "123456789";

        FileChunk record = new FileChunk();
        record.setId(IdUtil.get());
        record.setIdentifier(identifier);
        record.setFilePath("realPath");
        record.setChunkNumber(1);
        record.setExpirationTime(DateUtil.offsetDay(new Date(), 1));
        record.setCreateUser(userId);
        record.setCreateTime(new Date());
        boolean save = fileChunkService.save(record);
        Assert.isTrue(save);

        QueryUploadedChunksDTO context = new QueryUploadedChunksDTO();
        context.setIdentifier(identifier);
        context.setUserId(userId);

        UploadedChunksVO vo = userFileService.getUploadedChunks(context);
        Assert.notNull(vo);
        Assert.notEmpty(vo.getUploadedChunks());
    }

    /**
     * 测试文件分片上传成功
     */
    @Test
    public void uploadWithChunkTest() throws InterruptedException {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CountDownLatch countDownLatch = new CountDownLatch(10);
        for (int i = 0; i < 10; i++) {
            new ChunkUploader(countDownLatch, i + 1, 10, userFileService, userId, userInfoVO.getRootFileId()).start();
        }
        countDownLatch.await();
    }

    @AllArgsConstructor
    private static class ChunkUploader extends Thread {

        private CountDownLatch countDownLatch;

        private Integer chunk;

        private Integer chunks;

        private UserFileService userFileService;

        private Long userId;

        private Long parentId;

        /**
         * 1、上传文件分片
         * 2、根据上传的结果来调用文件分片合并
         */
        @Override
        public void run() {
            super.run();
            MultipartFile file = genarateMultipartFile();
            Long totalSize = file.getSize() * chunks;
            String filename = "test.txt";
            String identifier = "123456789";

            FileChunkUploadDTO fileChunkUploadContext = new FileChunkUploadDTO();
            fileChunkUploadContext.setFilename(filename);
            fileChunkUploadContext.setIdentifier(identifier);
            fileChunkUploadContext.setTotalChunks(chunks);
            fileChunkUploadContext.setChunkNumber(chunk);
            fileChunkUploadContext.setCurrentChunkSize(file.getSize());
            fileChunkUploadContext.setTotalSize(totalSize);
            fileChunkUploadContext.setFile(file);
            fileChunkUploadContext.setUserId(userId);

            FileChunkUploadVO fileChunkUploadVO = userFileService.chunkUpload(fileChunkUploadContext);

            if (fileChunkUploadVO.getMergeFlag().equals(MergeFlagEnum.READY.getCode())) {
                System.out.println("分片 " + chunk + " 检测到可以合并分片");

                FileChunkMergeDTO fileChunkMergeContext = new FileChunkMergeDTO();
                fileChunkMergeContext.setFilename(filename);
                fileChunkMergeContext.setIdentifier(identifier);
                fileChunkMergeContext.setTotalSize(totalSize);
                fileChunkMergeContext.setParentId(parentId);
                fileChunkMergeContext.setUserId(userId);

                userFileService.mergeFile(fileChunkMergeContext);
                countDownLatch.countDown();
            } else {
                countDownLatch.countDown();
            }

        }

    }


    /**
     * 生成模拟的网络文件实体
     *
     * @return
     */
    private static MultipartFile genarateMultipartFile() {
        MultipartFile file = null;
        try {
            StringBuffer stringBuffer = new StringBuffer();
            for (int i = 0; i < 1024 * 1024; i++) {
                stringBuffer.append("a");
            }
            file = new MockMultipartFile("file", "test.txt", "multipart/form-data", stringBuffer.toString().getBytes("UTF-8"));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return file;
    }


    /**
     * 测试文件夹树查询
     */
    @Test
    public void getFolderTreeNodeVOListTest() {

        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-1");

        Long fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        context.setFolderName("folder-name-2");

        fileId = userFileService.createFolder(context);
        Assert.notNull(fileId);

        context.setFolderName("folder-name-2-1");
        context.setParentId(fileId);

        userFileService.createFolder(context);
        Assert.notNull(fileId);

        QueryFolderTreeDTO queryFolderTreeContext = new QueryFolderTreeDTO();
        queryFolderTreeContext.setUserId(userId);
        List<FolderTreeNodeVO> folderTree = userFileService.getFolderTree(queryFolderTreeContext);

        Assert.isTrue(folderTree.size() == 1);
        folderTree.stream().forEach(FolderTreeNodeVO::print);
    }

    /**
     * 测试文件搜索成功
     */
    @Test
    public void testSearchSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-1");

        Long folder1 = userFileService.createFolder(context);
        Assert.notNull(folder1);

        FileSearchDTO fileSearchContext = new FileSearchDTO();
        fileSearchContext.setUserId(userId);
        fileSearchContext.setKeyword("folder-name");
        List<FileSearchResultVO> result = userFileService.search(fileSearchContext);
        Assert.notEmpty(result);

        fileSearchContext.setKeyword("name-1");
        result = userFileService.search(fileSearchContext);
        Assert.isTrue(CollectionUtils.isEmpty(result));
    }

    /**
     * 测试查询文件面包屑导航列表成功
     */
    @Test
    public void testGetBreadcrumbsSuccess() {
        Long userId = register();
        UserInfoVO userInfoVO = info(userId);

        CreateFolderDTO context = new CreateFolderDTO();
        context.setParentId(userInfoVO.getRootFileId());
        context.setUserId(userId);
        context.setFolderName("folder-name-1");

        Long folder1 = userFileService.createFolder(context);
        Assert.notNull(folder1);

        QueryBreadcrumbsDTO queryBreadcrumbsContext = new QueryBreadcrumbsDTO();
        queryBreadcrumbsContext.setFileId(folder1);
        queryBreadcrumbsContext.setUserId(userId);

        List<BreadcrumbVO> result = userFileService.getBreadcrumbs(queryBreadcrumbsContext);
        Assert.notEmpty(result);
        Assert.isTrue(result.size() == 2);
    }


}
