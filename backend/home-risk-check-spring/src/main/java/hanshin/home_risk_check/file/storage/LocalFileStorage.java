package hanshin.home_risk_check.file.storage;

import hanshin.home_risk_check.file.enums.ImageType;
import hanshin.home_risk_check.global.exception.BusinessException;
import hanshin.home_risk_check.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
@ConditionalOnProperty(
        name = "spring.cloud.aws.s3.enabled",
        havingValue = "false"
)
public class LocalFileStorage implements FileStorage{

    private final String uploadPrefix;
    private final Path bucket;

    public LocalFileStorage(
            @Value("${file.storage.upload-prefix}") String uploadPrefix,
            @Value("${local.storage.bucket}") String bucket
    ) {
        Assert.hasText(uploadPrefix, "uploadPrefix 설정 필요");
        Assert.hasText(bucket, "bucket 설정 필요");

        this.uploadPrefix = uploadPrefix;
        this.bucket = Path.of(bucket)
                          .toAbsolutePath()
                          .normalize();
    }

    @Override
    public String upload(MultipartFile file) {
        String storageKey = createStorageKey(file);
        Path path = resolvePath(storageKey);

        try {
            Files.createDirectories(path.getParent());
            Files.createFile(path);

            try (InputStream input = file.getInputStream();
                 OutputStream output = Files.newOutputStream(path, StandardOpenOption.WRITE)
            ) {
                input.transferTo(output);
            }
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, e);
        }

        return storageKey;
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }

        Path path = resolvePath(storageKey);

        try {
            if (Files.deleteIfExists(path)) {
                log.debug("로컬 파일 삭제 성공 - storageKey={}", storageKey);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("업로드 실패 복구 중 파일 삭제 실패했습니다.", e);
        }
    }

    @Override
    public String createStorageKey(MultipartFile file) {
        LocalDate date = LocalDate.now();
        String extension = ImageType.from(file.getContentType())
                                    .getExtension();

        return "%s/%d/%02d/%02d/%s%s".formatted(
                uploadPrefix,
                date.getYear(),
                date.getMonthValue(),
                date.getDayOfMonth(),
                UUID.randomUUID(),
                extension
        );
    }

    // 저장 경로 생성
    // TODO : 파일 관련 에러 코드 설정
    private Path resolvePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("저장 키가 비어 있습니다.");
        }

        if (Path.of(storageKey).isAbsolute()) {
            throw new IllegalArgumentException("절대 경로는 허용되지 않습니다.");
        }

        Path targetPath = bucket.resolve(storageKey).normalize();

        if (!targetPath.startsWith(bucket) || targetPath.equals(bucket)) {
            throw new IllegalArgumentException("잘못된 파일 경로입니다.");
        }

        return targetPath;
    }
}