package hanshin.home_risk_check.file.mapper;

import hanshin.home_risk_check.file.dto.ImageFileResponse;
import hanshin.home_risk_check.file.entity.ImageFile;
import hanshin.home_risk_check.file.util.FileUrlResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ImageFileResponseMapper {

    private final FileUrlResolver fileUrlResolver;

    public ImageFileResponse toResponse(ImageFile imageFile) {
        return ImageFileResponse.builder()
                                .id(imageFile.getId())
                                .url(fileUrlResolver.toUrl(imageFile.getStorageKey()))
                                .originalName(imageFile.getOriginalName())
                                .build();
    }
}