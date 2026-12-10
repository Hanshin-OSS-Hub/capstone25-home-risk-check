package hanshin.home_risk_check.file.enums;

import hanshin.home_risk_check.global.exception.BusinessException;
import hanshin.home_risk_check.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import java.util.Arrays;

@Getter
@RequiredArgsConstructor
public enum ImageType {

    JPEG("image/jpeg", ".jpg"),
    PNG("image/png", ".png");

    private final String imageType;
    private final String extension;

    public static boolean isAllowed(String imageType) {
        return Arrays.stream(values())
                     .anyMatch(type -> type.imageType.equals(imageType));
    }

    public static ImageType from(String imageType) {
        return Arrays.stream(values())
                     .filter(type -> type.imageType.equals(imageType))
                     .findFirst()
                     .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_IMAGE_TYPE));
    }
}