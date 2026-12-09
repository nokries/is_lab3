package org.example.is_lab1.services;

import org.example.is_lab1.exceptions.StorageUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;


@Service
public class S3StorageService {
    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);

    private final S3Client s3Client;
    private final String bucket;
    private volatile boolean bucketChecked;

    public S3StorageService(S3Client s3Client, @Value("${s3.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    /** Фаза 1 (prepare) */
    public void upload(String key, byte[] content, String contentType) {
        try {
            ensureBucket();
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(contentType)
                            .build(),
                    RequestBody.fromBytes(content));
        } catch (RuntimeException e) {
            bucketChecked = false;
            log.error("S3 upload failed (key={})", key, e);
            throw new StorageUnavailableException("Файловое хранилище недоступно: не удалось сохранить файл", e);
        }
    }

    /** Откат */
    public void delete(String key) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (RuntimeException e) {
            throw new StorageUnavailableException("Файловое хранилище недоступно: не удалось удалить файл " + key, e);
        }
    }

    public ResponseInputStream<GetObjectResponse> download(String key) {
        try {
            return s3Client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (NoSuchKeyException e) {
            throw new jakarta.persistence.EntityNotFoundException("Файл не найден в хранилище");
        } catch (RuntimeException e) {
            throw new StorageUnavailableException("Файловое хранилище недоступно: не удалось получить файл", e);
        }
    }

    private void ensureBucket() {
        if (bucketChecked) {
            return;
        }
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (NoSuchBucketException e) {
            log.info("Бакет {} не найден, создаем", bucket);
            try {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } catch (BucketAlreadyOwnedByYouException ignored) {

            }
        }
        bucketChecked = true;
    }
}
