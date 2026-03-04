package com.example.platform.core.storage.engine.minio;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSONObject;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.*;
import com.example.platform.core.constants.BaseConstant;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.storage.core.AbstractStorageEngine;
import com.example.platform.core.storage.core.context.*;
import com.example.platform.core.storage.engine.minio.config.MinioStorageEngineConfig;
import com.example.platform.core.utils.FileUtil;
import com.example.platform.core.utils.UUIDUtil;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import io.minio.MinioClient;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


/**
 * 对接Minio的文件存储引擎实现方案
 * 使用Minio存储引擎打开@Component，其他存储引擎类添加@Component！！！
 */
@Slf4j
@Component
public class MinioStorageEngine extends AbstractStorageEngine {

    private static final Integer TEN_THOUSAND_INT = 10000;

    private static final Integer FIVE_MB = 1024 * 1024 * 5;

    private static final String CACHE_KEY_TEMPLATE = "oss_cache_upload_id_%s_%s";

    private static final String IDENTIFIER_KEY = "identifier";

    private static final String UPLOAD_ID_KEY = "uploadId";

    private static final String USER_ID_KEY = "userId";

    private static final String PART_NUMBER_KEY = "partNumber";

    private static final String E_TAG_KEY = "eTag";

    private static final String PART_SIZE_KEY = "partSize";

    private static final String PART_CRC_KEY = "partCRC";

    @Resource
    private MinioStorageEngineConfig config;

    @Resource
    private MinioClient client;

    @Resource
    private AmazonS3 amazonS3;

    /**
     * 执行保存物理文件的动作
     * 下沉到具体的子类去实现
     *
     * @param context
     */
    @Override
    protected void doStore(StoreFileDTO context) {
        String realPath = getFilePath(FileUtil.getFileSuffix(context.getFileName()));
        amazonS3.putObject(config.getBucketName(), realPath, context.getInputStream(), null);
        context.setFilePath(realPath);
    }

    // minio client
//    protected void doStore(StoreFileDTO context) {
//        String realPath = getFilePath(FileUtil.getFileSuffix(context.getFileName()));
//        String contentType = FileUtil.getContentType(realPath);
//        try {
//            client.putObject(PutObjectArgs.builder()
//                    .bucket(config.getBucketName())
//                    .object(realPath)
//                    .stream(context.getInputStream(), context.getInputStream().available(), -1)
//                    .contentType(contentType)
//                    .build());
//        }catch (Exception e) {
//            throw new RuntimeException(e);
//        }
//        //client.putObject(config.getBucketName(), realPath, context.getInputStream());
//        context.setFilePath(realPath);
//    }


    /**
     * 执行删除物理文件的动作
     * 下沉到子类去实现
     *
     * @param context
     */
    @Override
    protected void doDelete(DeleteFileDTO context) {
        List<String> realFilePathList = context.getFilePathList();
        realFilePathList.stream().forEach(realPath -> {
            // 文件分片的存储路径
            if (checkHaveParams(realPath)) {
                JSONObject params = analysisUrlParams(realPath);
                if (!params.isEmpty()) {
                    String uploadId = params.getString(UPLOAD_ID_KEY);
                    String identifier = params.getString(IDENTIFIER_KEY);
                    Long userId = params.getLong(USER_ID_KEY);
                    String cacheKey = getCacheKey(identifier, userId);
                    getCache().evict(cacheKey);

                    try {
                        AbortMultipartUploadRequest request = new AbortMultipartUploadRequest(config.getBucketName(), getBaseUrl(realPath), uploadId);
                        amazonS3.abortMultipartUpload(request);
                    } catch (Exception e) {

                    }
                }
            }
            // 普通文件的物理删除
            else {
                amazonS3.deleteObject(config.getBucketName(), realPath);
            }
        });
    }

    /**
     * 执行保存文件分片
     * 下沉到底层去实现
     *
     * @param context
     * @throws IOException
     */
    @Override
    protected void doStoreChunk(StoreFileChunkDTO context) throws IOException {
        if (context.getTotalChunks() > TEN_THOUSAND_INT) {
            throw new GlobalException("分片数超过了限制，分片数不得大于： " + TEN_THOUSAND_INT);
        }

        String cacheKey = getCacheKey(context.getIdentifier(), context.getUserId());
        MinioStorageEngine.ChunkUploadEntity entity = getCache().get(cacheKey, MinioStorageEngine.ChunkUploadEntity.class);
        if (Objects.isNull(entity)) {
            entity = initChunkUpload(context.getFilename(), cacheKey);
        }

        UploadPartRequest request = new UploadPartRequest();
        request.setBucketName(config.getBucketName());
        request.setKey(entity.getObjectKey());
        request.setUploadId(entity.getUploadId());
        request.setInputStream(context.getInputStream());
        request.setPartSize(context.getCurrentChunkSize());
        request.setPartNumber(context.getChunkNumber());
        UploadPartResult result = amazonS3.uploadPart(request);
        log.info("doStoreChunk request: {}", request); //eg: com.aliyun.oss.model.UploadPartRequest@236e5694

        if (Objects.isNull(result)) {
            throw new GlobalException("文件分片上传失败");
        }

        PartETag partETag = result.getPartETag();

        // 拼装文件分片的url
        JSONObject params = new JSONObject();
        params.put(IDENTIFIER_KEY, context.getIdentifier());
        params.put(UPLOAD_ID_KEY, entity.getUploadId());
        params.put(USER_ID_KEY, context.getUserId());
        params.put(PART_NUMBER_KEY, partETag.getPartNumber());
        params.put(E_TAG_KEY, partETag.getETag());
        //eg doStoreChunk params: {"identifier":"e46786a3e33cf44d2d197b5cfb476017","uploadId":"18B34DC14412407F8F314954E900FFE8","partSize":1048576,"partNumber":1,"eTag":"3C6D40DE0DFA0B0875E63CF1C98DB153","userId":1793902911041658880,"partCRC":7792311631902044133}
        log.info("doStoreChunk params: {}", params);

        String realPath = assembleUrl(entity.getObjectKey(), params);
        //eg doStoreChunk realPath: 2024/5/29/573E61A5C6E848CCA8B246711C74D532大阪攻略.20240510docx.docx?identifier=e46786a3e33cf44d2d197b5cfb476017&uploadId=18B34DC14412407F8F314954E900FFE8&partSize=1048576&partNumber=1&eTag=3C6D40DE0DFA0B0875E63CF1C98DB153&userId=1793902911041658880&partCRC=7792311631902044133
        log.info("doStoreChunk realPath: {}", realPath);

        context.setFilePath(realPath);
    }

    /**
     * 执行文件分片的动作
     * 下沉到子类实现
     *
     * @param context
     */
    @Override
    protected void doMergeFile(MergeFileDTO context) throws IOException {
        String cacheKey = getCacheKey(context.getIdentifier(), context.getUserId());
        log.info("doMergeFile cacheKey: {}", cacheKey);
        ChunkUploadEntity entity = getCache().get(cacheKey, ChunkUploadEntity.class);
        log.info("doMergeFile entity: {}", entity);
        if (Objects.isNull(entity)) {
            throw new GlobalException("文件分片合并失败，文件的唯一标识为：" + context.getIdentifier());
        }

        List<String> chunkPaths = context.getFilePathList();
        log.info("doMergeFile chunkPaths: {}", chunkPaths);

        List<PartETag> partETags = Lists.newArrayList();
        if (CollectionUtils.isNotEmpty(chunkPaths)) {
            partETags = chunkPaths.stream()
                    .filter(StringUtils::isNotBlank)
                    .map(this::analysisUrlParams)
                    .filter(Objects::nonNull)
                    .filter(jsonObject -> !jsonObject.isEmpty())
                    .map(jsonObject -> new PartETag(jsonObject.getIntValue(PART_NUMBER_KEY),
                            jsonObject.getString(E_TAG_KEY)
                    )).collect(Collectors.toList());
        }
        log.info("doMergeFile partETags: {}", partETags);

        CompleteMultipartUploadRequest request = new CompleteMultipartUploadRequest(config.getBucketName(), entity.getObjectKey(), entity.uploadId, partETags);
        CompleteMultipartUploadResult result = amazonS3.completeMultipartUpload(request);
        if (Objects.isNull(result)) {
            throw new GlobalException("文件分片合并失败，文件的唯一标识为：" + context.getIdentifier());
        }

        getCache().evict(cacheKey);
        context.setFilePath(entity.getObjectKey());
    }

    /**
     * 读取文件内容并写入到输出流中
     * 下沉到子类去实现
     *
     * @param context
     */
    @Override
    protected void doReadFile(ReadFileDTO context) throws IOException {
        S3Object s3Object = amazonS3.getObject(config.getBucketName(), context.getFilePath());
        if (Objects.isNull(s3Object)) {
            throw new GlobalException("文件读取失败，文件的名称为：" + context.getFilePath());
        }
        FileUtil.writeStream2StreamNormal(s3Object.getObjectContent(), context.getOutputStream());
    }


    /*****************************************private*****************************************/
    /**
     * 获取对象的完整名称
     * 年/月/日/UUID.fileSuffix
     *
     * @param fileSuffix
     * @return
     */
    private String getFilePath(String fileSuffix) {
        return new StringBuffer()
                .append(DateUtil.thisYear())
                .append(BaseConstant.SLASH_STR)
                .append(DateUtil.thisMonth() + 1)
                .append(BaseConstant.SLASH_STR)
                .append(DateUtil.thisDayOfMonth())
                .append(BaseConstant.SLASH_STR)
                .append(UUIDUtil.getUUID())
                .append(fileSuffix)
                .toString();
    }

    /**
     * 初始化文件分片上传
     * <p>
     * 1、执行初始化请求
     * 2、保存初始化结果到缓存中
     *
     * @param filename
     * @param cacheKey
     * @return
     */
    private ChunkUploadEntity initChunkUpload(String filename, String cacheKey) {
        String filePath = getFilePath(filename);
        String bucketName = config.getBucketName();

//        String contentType = FileUtil.getContentType(filePath);
//        ObjectMetadata objectMetadata = new ObjectMetadata();
//        objectMetadata.setContentType(contentType);
        //InitiateMultipartUploadResult result = amazonS3.initiateMultipartUpload(new InitiateMultipartUploadRequest(bucketName, filePath).withObjectMetadata(objectMetadata));

        InitiateMultipartUploadResult result = amazonS3.initiateMultipartUpload(new InitiateMultipartUploadRequest(bucketName, filePath));
        if (Objects.isNull(result)) {
            throw new GlobalException("文件分片上传初始化失败");
        }

        ChunkUploadEntity entity = new ChunkUploadEntity();
        entity.setObjectKey(filePath);
        entity.setUploadId(result.getUploadId());

        getCache().put(cacheKey, entity);

        return entity;
    }

    /**
     * 该实体为文件分片上传树池化之后的全局信息载体
     */
    @AllArgsConstructor
    @NoArgsConstructor
    @Getter
    @Setter
    @EqualsAndHashCode
    @ToString
    public static class ChunkUploadEntity implements Serializable {

        private static final long serialVersionUID = -1646644250507942507L;

        /**
         * 分片上传全局唯一的uploadId
         */
        private String uploadId;

        /**
         * 文件分片上传的实体名称
         */
        private String objectKey;

    }

    /**
     * 拼装URL
     *
     * @param baseUrl
     * @param params
     * @return baseUrl?paramKey1=paramValue1&paramKey2=paramValue2
     */
    private String assembleUrl(String baseUrl, JSONObject params) {
        if (Objects.isNull(params) || params.isEmpty()) {
            return baseUrl;
        }
        StringBuffer urlStringBuffer = new StringBuffer(baseUrl);
        urlStringBuffer.append(BaseConstant.QUESTION_MARK_STR);
        List<String> paramsList = Lists.newArrayList();
        StringBuffer urlParamsStringBuffer = new StringBuffer();
        params.entrySet().forEach(entry -> {
            urlParamsStringBuffer.setLength(BaseConstant.ZERO_INT);
            urlParamsStringBuffer.append(entry.getKey());
            urlParamsStringBuffer.append(BaseConstant.EQUALS_MARK_STR);
            urlParamsStringBuffer.append(entry.getValue());
            paramsList.add(urlParamsStringBuffer.toString());
        });
        return urlStringBuffer.append(Joiner.on(BaseConstant.AND_MARK_STR).join(paramsList)).toString();
    }

    private boolean checkHaveParams(String url) {
        return StringUtils.isNotBlank(url) && url.indexOf(BaseConstant.QUESTION_MARK_STR) != BaseConstant.MINUS_ONE_INT;
    }
    private JSONObject analysisUrlParams(String url) {
        JSONObject result = new JSONObject();
        if (!checkHaveParams(url)) {
            return result;
        }
        String paramsPart = url.split(getSplitMark(BaseConstant.QUESTION_MARK_STR))[1];
        if (StringUtils.isNotBlank(paramsPart)) {
            List<String> paramPairList = Splitter.on(BaseConstant.AND_MARK_STR).splitToList(paramsPart);
            paramPairList.stream().forEach(paramPair -> {
                String[] paramArr = paramPair.split(getSplitMark(BaseConstant.EQUALS_MARK_STR));
                if (paramArr != null && paramArr.length == BaseConstant.TWO_INT) {
                    result.put(paramArr[0], paramArr[1]);
                }
            });
        }
        return result;
    }
    private String getSplitMark(String mark) {
        return new StringBuffer(BaseConstant.LEFT_BRACKET_STR)
                .append(mark)
                .append(BaseConstant.RIGHT_BRACKET_STR)
                .toString();
    }
    private String getCacheKey(String identifier, Long userId) {
        return String.format(CACHE_KEY_TEMPLATE, identifier, userId);
    }
    private String getBaseUrl(String url) {
        if (StringUtils.isBlank(url)) {
            return BaseConstant.EMPTY_STR;
        }
        if (checkHaveParams(url)) {
            return url.split(getSplitMark(BaseConstant.QUESTION_MARK_STR))[0];
        }
        return url;
    }


}
