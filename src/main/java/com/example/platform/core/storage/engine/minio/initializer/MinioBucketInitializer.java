package com.example.platform.core.storage.engine.minio.initializer;

import com.aliyun.oss.OSSClient;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.storage.engine.minio.config.MinioStorageEngineConfig;
import com.example.platform.core.storage.engine.oss.config.OssStorageEngineConfig;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;


/**
 * OSS桶初始化器
 */
@Component
@Slf4j
public class MinioBucketInitializer implements CommandLineRunner {

    @Autowired
    private MinioStorageEngineConfig config;

    @Autowired
    private MinioClient minioClient;

    @Override
    public void run(String... args) throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(config.getBucketName()).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(config.getBucketName()).build());
            log.info("bucket create success, bucket name >>> {} <<<", config.getBucketName());
            return;
        }

        log.info("the bucket " + config.getBucketName() + " have been created!");
    }


}
