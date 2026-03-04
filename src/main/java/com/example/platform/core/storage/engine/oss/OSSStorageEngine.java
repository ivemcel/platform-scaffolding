package com.example.platform.core.storage.engine.oss;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSONObject;
import com.aliyun.oss.OSSClient;
import com.aliyun.oss.model.*;
import com.example.platform.core.constants.BaseConstant;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.lock.core.annotation.Lock;
import com.example.platform.core.storage.core.AbstractStorageEngine;
import com.example.platform.core.storage.core.context.*;
import com.example.platform.core.storage.engine.oss.config.OssStorageEngineConfig;
import com.example.platform.core.utils.FileUtil;
import com.example.platform.core.utils.UUIDUtil;
import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;

import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 对接阿里云OSS的文件存储引擎实现方案
 * 注释掉其他StorageEngine配置，只保留OSSStorageEngine即可开启OSS存储！！
 */
@Slf4j
//@Component
public class OSSStorageEngine extends AbstractStorageEngine {

    private static final Integer TEN_THOUSAND_INT = 10000;

    private static final String CACHE_KEY_TEMPLATE = "oss_cache_upload_id_%s_%s";

    private static final String IDENTIFIER_KEY = "identifier";

    private static final String UPLOAD_ID_KEY = "uploadId";

    private static final String USER_ID_KEY = "userId";

    private static final String PART_NUMBER_KEY = "partNumber";

    private static final String E_TAG_KEY = "eTag";

    private static final String PART_SIZE_KEY = "partSize";

    private static final String PART_CRC_KEY = "partCRC";

    @Autowired
    private OssStorageEngineConfig config;

    @Autowired
    private OSSClient client;

    /**
     * 单文件上传
     * 执行保存物理文件的动作
     * 下沉到具体的子类去实现
     *
     * @param context
     */
    @Override
    protected void doStore(StoreFileDTO context) throws IOException {
        //FileName(): IMG_0824.JPG
        //FileSuffix: .jpg
        //realPath: 2024/5/29/B84F7A931E8346718CE9B894C95224FC.jpg
        String realPath = getFilePath(FileUtil.getFileSuffix(context.getFileName()));
        client.putObject(config.getBucketName(), realPath, context.getInputStream());
        context.setFilePath(realPath);
    }

    /**
     * 执行删除物理文件的动作
     * 下沉到子类去实现
     * <p>
     * 1、获取所有需要删除的文件存储路径
     * 2、如果该存储路径是一个文件分片的路径，截取出对应的Object的name，然后取消文件分片的操作
     * 3、如果是一个正常的文件存储路径，直接执行物理删除即可
     *
     * @param context
     * @throws IOException
     */
    @Override
    protected void doDelete(DeleteFileDTO context) throws IOException {
        List<String> realFilePathList = context.getFilePathList();
        realFilePathList.stream().forEach(realPath -> {
            // 文件分片的存储路径
            if (checkHaveParams(realPath)) {
                JSONObject params = analysisUrlParams(realPath);
                if (Objects.nonNull(params) && !params.isEmpty()) {
                    String uploadId = params.getString(UPLOAD_ID_KEY);
                    String identifier = params.getString(IDENTIFIER_KEY);
                    Long userId = params.getLong(USER_ID_KEY);
                    String cacheKey = getCacheKey(identifier, userId);

                    getCache().evict(cacheKey);

                    try {
                        AbortMultipartUploadRequest request = new AbortMultipartUploadRequest(config.getBucketName(), getBaseUrl(realPath), uploadId);
                        client.abortMultipartUpload(request);
                    } catch (Exception e) {

                    }
                }
            }
            // 普通文件的物理删除
            else {
                client.deleteObject(config.getBucketName(), realPath);
            }

        });
    }

    /**
     * 执行保存文件分片
     * 下沉到底层去实现
     * <p>
     * OSS文件分片上传的步骤：
     * 1、初始化文件分片上传，获取一个全局唯一的uploadId
     * 2、并发上传文件分片，每一个文件分片都需要带有初始化返回的uploadId
     * 3、所有分片上传完成，触发文件分片合并的操作
     * <p>
     * 难点：
     * 1、我们的分片上传是在一个多线程并发环境下运行的，我们的程序需要保证我们的初始化分片上传的操作只有一个线程可以做
     * 2、我们所有的文件分片都需要带有一个全局唯一的uploadId,该uploadId就需要放到一个线程的共享空间中
     * 3、我们需要保证每一个文件分片都能够单独的去调用文件分片上传，而不是依赖于全局的uploadId
     * <p>
     * 解决方案：
     * 1、加锁，我们目前首先按照单体架构去考虑，使用JVM的锁去保证一个线程初始化文件分片上传，如果后续扩展成分布式的架构，需更换分布式锁
     * 2、使用缓存，缓存分为本地缓存以及分布式缓存（比如Redis），我们由于当前是一个单体架构，可以考虑使用本地缓存，但是，后期的项目额度分布式架构
     * 升级之后，同样要升级我们的缓存为分布式缓存，与其后期升级，我们还是第一版本就支持分布式缓存比较好
     * 3、我们要想把每一个文件的Key都能够通过文件的url来获取，就需要定义一种数据格式，支持我们添加附件数据，并且可以很方便的解析出来，我们的实现方案，可以参考
     * 网络请求的URL格式：fileRealPath?paramKey=paramValue
     * <p>
     * 具体的实现逻辑：
     * 1、校验文件分片数不得大于10000
     * 2、获取缓存key
     * 3、通过缓存key获取初始化后的实体对象，获取全局的uploadId和ObjectName
     * 4、如果获取为空，直接初始化
     * 5、执行文件分片上传的操作
     * 6、上传完成后，将全局的参数封装成一个可识别的url，保存在上下文里面，用于业务的落库操作
     *
     * @param context
     * @throws IOException
     */
    @Lock(name = "ossDoStoreChunkLock", keys = {"#context.userId", "#context.identifier"}, expireSecond = 10L)
    @Override
    protected void doStoreChunk(StoreFileChunkDTO context) throws IOException {

        if (context.getTotalChunks() > TEN_THOUSAND_INT) {
            throw new GlobalException("分片数超过了限制，分片数不得大于： " + TEN_THOUSAND_INT);
        }

        String cacheKey = getCacheKey(context.getIdentifier(), context.getUserId());
        log.info("doStoreChunk cacheKey: " + cacheKey); //eg: oss_cache_upload_id_e46786a3e33cf44d2d197b5cfb476017_1793902911041658880

        ChunkUploadEntity entity = getCache().get(cacheKey, ChunkUploadEntity.class);
        log.info("doStoreChunk entity: {}", entity);

        if (Objects.isNull(entity)) {
            entity = initChunkUpload(context.getFilename(), cacheKey);
            log.info("doStoreChunk initChunkUpload entity: {}", entity); //eg:OSSStorageEngine.ChunkUploadEntity(uploadId=18B34DC14412407F8F314954E900FFE8, objectKey=2024/5/29/573E61A5C6E848CCA8B246711C74D532大阪攻略.20240510docx.docx)
        }

        UploadPartRequest request = new UploadPartRequest();
        request.setBucketName(config.getBucketName());
        request.setKey(entity.getObjectKey());
        request.setUploadId(entity.getUploadId());
        request.setInputStream(context.getInputStream());
        request.setPartSize(context.getCurrentChunkSize());
        request.setPartNumber(context.getChunkNumber());
        UploadPartResult result = client.uploadPart(request);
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
        params.put(PART_SIZE_KEY, partETag.getPartSize());
        params.put(PART_CRC_KEY, partETag.getPartCRC());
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
     * <p>
     * 1、获取缓存信息，拿到全局的uploadId
     * 2、从上下文信息里面获取所有的分片的URL，解析出需要执行文件合并请求的参数
     * 3、执行文件合并的请求
     * 4、清除缓存
     * 5、设置返回结果
     *
     * @param context
     */
    @Override
    protected void doMergeFile(MergeFileDTO context) throws IOException {

        String cacheKey = getCacheKey(context.getIdentifier(), context.getUserId());
        //eg: doMergeFile cacheKey: oss_cache_upload_id_6c9b913cbe9ef5ea40b12b225cb515a3_1793902911041658880
        log.info("doMergeFile cacheKey: {}", cacheKey);
        ChunkUploadEntity entity = getCache().get(cacheKey, ChunkUploadEntity.class);
        //eg doMergeFile entity: OSSStorageEngine.ChunkUploadEntity(uploadId=B75F8B2963CA45F893C24B6BDD659208, objectKey=2024/5/29/5E83A8D085594B2DA1E1D5F62E8674EB大阪.jpg)
        log.info("doMergeFile entity: {}", entity);
        if (Objects.isNull(entity)) {
            throw new GlobalException("文件分片合并失败，文件的唯一标识为：" + context.getIdentifier());
        }

        List<String> chunkPaths = context.getFilePathList();
        // doMergeFile chunkPaths:
        // [2024/5/29/5E83A8D085594B2DA1E1D5F62E8674EB大阪.jpg?identifier=6c9b913cbe9ef5ea40b12b225cb515a3&uploadId=B75F8B2963CA45F893C24B6BDD659208&partSize=1048576&partNumber=1&eTag=D4428CEAFE923F251387B14B20B9A88F&userId=1793902911041658880&partCRC=8478922814629282271,
        // 2024/5/29/5E83A8D085594B2DA1E1D5F62E8674EB大阪.jpg?identifier=6c9b913cbe9ef5ea40b12b225cb515a3&uploadId=B75F8B2963CA45F893C24B6BDD659208&partSize=1457573&partNumber=2&eTag=892E92EE9166924E681D43E4897C0A37&userId=1793902911041658880&partCRC=4831941149655105952]
        log.info("doMergeFile chunkPaths: {}", chunkPaths);

        List<PartETag> partETags = Lists.newArrayList();
        if (CollectionUtils.isNotEmpty(chunkPaths)) {
            partETags = chunkPaths.stream()
                    .filter(StringUtils::isNotBlank)
                    .map(this::analysisUrlParams)
                    .filter(Objects::nonNull)
                    .filter(jsonObject -> !jsonObject.isEmpty())
                    .map(jsonObject -> new PartETag(jsonObject.getIntValue(PART_NUMBER_KEY),
                            jsonObject.getString(E_TAG_KEY),
                            jsonObject.getLongValue(PART_SIZE_KEY),
                            jsonObject.getLong(PART_CRC_KEY)
                    )).collect(Collectors.toList());
        }
        log.info("doMergeFile partETags: {}", partETags); // eg partETags: [com.aliyun.oss.model.PartETag@3d9a2a47, com.aliyun.oss.model.PartETag@772c97cf]

        CompleteMultipartUploadRequest request = new CompleteMultipartUploadRequest(config.getBucketName(), entity.getObjectKey(), entity.uploadId, partETags);
        CompleteMultipartUploadResult result = client.completeMultipartUpload(request);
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
        OSSObject ossObject = client.getObject(config.getBucketName(), context.getFilePath());
        if (Objects.isNull(ossObject)) {
            throw new GlobalException("文件读取失败，文件的名称为：" + context.getFilePath());
        }
        FileUtil.writeStream2StreamNormal(ossObject.getObjectContent(), context.getOutputStream());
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

    /**
     * 获取基础URL
     *
     * @param url
     * @return
     */
    private String getBaseUrl(String url) {
        if (StringUtils.isBlank(url)) {
            return BaseConstant.EMPTY_STR;
        }
        if (checkHaveParams(url)) {
            return url.split(getSplitMark(BaseConstant.QUESTION_MARK_STR))[0];
        }
        return url;
    }

    /**
     * 获取截取字符串的关键标识
     * 由于java的字符串分割会按照正则去截取
     * 我们的URL会影响标识的识别，故添加左右中括号去分组
     *
     * @param mark
     * @return
     */
    private String getSplitMark(String mark) {
        return new StringBuffer(BaseConstant.LEFT_BRACKET_STR)
                .append(mark)
                .append(BaseConstant.RIGHT_BRACKET_STR)
                .toString();
    }

    /**
     * 分析URL参数
     *
     * @param url
     * @return
     */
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

    /**
     * 检查是否是含有参数的URL
     *
     * @param url
     * @return
     */
    private boolean checkHaveParams(String url) {
        return StringUtils.isNotBlank(url) && url.indexOf(BaseConstant.QUESTION_MARK_STR) != BaseConstant.MINUS_ONE_INT;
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

        InitiateMultipartUploadRequest request = new InitiateMultipartUploadRequest(config.getBucketName(), filePath);
        InitiateMultipartUploadResult result = client.initiateMultipartUpload(request);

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

        private static final long serialVersionUID = -1646644290507942507L;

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
     * 获取分片上传的缓存Key
     *
     * @param identifier
     * @param userId
     * @return
     */
    private String getCacheKey(String identifier, Long userId) {
        return String.format(CACHE_KEY_TEMPLATE, identifier, userId);
    }

}
