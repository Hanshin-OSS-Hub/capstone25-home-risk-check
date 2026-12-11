package hanshin.home_risk_check.file.util;

import hanshin.home_risk_check.file.entity.ImageFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

@Component
public class FileUrlResolver {

    private final String baseUrl;

    public FileUrlResolver(
            @Value("${file.storage.base-url}") String baseUrl
    ) {
        Assert.hasText(baseUrl, "file.storage.base-url 설정이 필요합니다.");
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public String toUrl(String storageKey) {
        if (!StringUtils.hasText(storageKey)) {
            return null;
        }
        if (storageKey.startsWith("http://") || storageKey.startsWith("https://")) {
            return storageKey;
        }
        return baseUrl + (storageKey.startsWith("/") ? "" : "/") + storageKey;
    }

    public String toUrl(ImageFile imageFile) {
        return imageFile != null ? toUrl(imageFile.getStorageKey()) : null;
    }
}