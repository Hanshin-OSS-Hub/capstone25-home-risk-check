package hanshin.home_risk_check.file.controller;

import hanshin.home_risk_check.file.dto.ImageFileResponse;
import hanshin.home_risk_check.file.service.ImageFileService;
import hanshin.home_risk_check.global.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/api/images")
public class ImageFileController {

    private final ImageFileService imageFileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<ImageFileResponse>>> uploadImages(
            @RequestPart("files") List<MultipartFile> files
    ) {
        List<ImageFileResponse> imageFileResponses = imageFileService.uploadImageFiles(files);
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(ApiResponse.success(HttpStatus.CREATED.value(), "이미지 업로드 성공", imageFileResponses));
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteImages(@PathVariable Long imageId) {
        imageFileService.deleteImages(List.of(imageId));
        return ResponseEntity.status(HttpStatus.OK)
                             .body(ApiResponse.success(HttpStatus.OK.value(), "이미지 삭제 성공", null));
    }
}