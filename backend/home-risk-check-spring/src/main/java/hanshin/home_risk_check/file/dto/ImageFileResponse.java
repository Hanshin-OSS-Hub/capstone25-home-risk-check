package hanshin.home_risk_check.file.dto;

import lombok.Builder;

@Builder
public record ImageFileResponse(
        Long id,
        String url,
        String originalName
) { }