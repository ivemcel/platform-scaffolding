package com.example.platform.core.storage.engine.minio.config;

import io.minio.MinioClient;
import lombok.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;


/**
 * OSS文件存储引擎配置类
 */
@Component
@Data
@ConfigurationProperties(prefix = "com.digital.drive.storage.engine.minio")
public class MinioStorageEngineConfig {

    private String endpoint;

    private String accessKey;

    private String secretKey;

    @Getter
    private String bucketName;


    /**
     * 注入OSS操作客户端对象
     *
     * @return
     */
    @Bean
    public MinioClient minioClient()  {

        MinioClient minioClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        return minioClient;
    }


}
