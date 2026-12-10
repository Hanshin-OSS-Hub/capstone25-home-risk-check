package hanshin.home_risk_check.file.storage;

import hanshin.home_risk_check.file.enums.ImageType;
import hanshin.home_risk_check.global.exception.BusinessException;
import hanshin.home_risk_check.global.exception.ErrorCode;
import io.awspring.cloud.s3.S3Exception;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import java.io.IOException;
import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
@ConditionalOnProperty(
        name = "spring.cloud.aws.s3.enabled",
        havingValue = "true"
)
public class S3FileStorage implements FileStorage {

    private final String uploadPrefix;
    private final String bucket;
    private final S3Client s3Client;

    public S3FileStorage(
            @Value("${file.storage.upload-prefix}") String uploadPrefix,
            @Value("${aws.s3.bucket}") String bucket,
            S3Client s3Client
    ) {
        this.uploadPrefix = uploadPrefix;
        this.bucket = bucket;
        this.s3Client = s3Client;
    }

    @Override
    public String upload(MultipartFile file) {
        validateBucket();
        String storageKey = createStorageKey(file);

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                                                       .bucket(bucket)
                                                       .key(storageKey)
                                                       .contentType(file.getContentType())
                                                       .contentLength(file.getSize())
                                                       .build();

            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return storageKey;
        } catch (IOException | S3Exception e) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, e);
        }
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        if (bucket == null || bucket.isBlank()) {
            log.warn("S3 bucket is empty. skip object delete. storageKey={}", storageKey);
            return;
        }

        try {
            DeleteObjectRequest request =
                    DeleteObjectRequest.builder()
                                       .bucket(bucket)
                                       .key(storageKey)
                                       .build();

            s3Client.deleteObject(request);
        } catch (S3Exception e) {
            log.warn("S3 object delete failed. storageKey={}", storageKey, e);
        }
    }

    @Override
    public String createStorageKey(MultipartFile file) {
        LocalDate now = LocalDate.now();
        String extension = ImageType.from(file.getContentType())
                                    .getExtension();

        return "%s/%d/%02d/%02d/%s%s".formatted(
                uploadPrefix,
                now.getYear(),
                now.getMonthValue(),
                now.getDayOfMonth(),
                UUID.randomUUID(),
                extension
        );
    }

    private void validateBucket() {
        if (bucket == null || bucket.isBlank()) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "S3 버킷 설정이 없습니다.");
        }
    }
}