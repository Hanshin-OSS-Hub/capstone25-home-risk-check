package hanshin.home_risk_check.file.service;

import hanshin.home_risk_check.file.dto.ImageFileResponse;
import hanshin.home_risk_check.file.entity.ImageFile;
import hanshin.home_risk_check.file.enums.ImageType;
import hanshin.home_risk_check.file.mapper.ImageFileResponseMapper;
import hanshin.home_risk_check.file.repository.ImageFileRepository;
import hanshin.home_risk_check.file.storage.FileStorage;
import hanshin.home_risk_check.global.exception.BusinessException;
import hanshin.home_risk_check.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageFileService {

    // 선 업로드 - 후 확정 방식
    // 선 업로드 (STAGED) : 사용자가 파일을 고르는 즉시 스토리지에 먼저 올리고 DB에 STAGED(임시 대기) 상태로 기록
    // 후 확정 (ACTIVE): 게시글이나 프로필이 최종 등록·수정될 때 연결된 이미지들만 ACTIVE 상태로 확정
    // 비동기 정리 (DELETED): 연결에서 빠지거나 끝내 확정되지 않고 남은 STAGED 파일들은 스케줄러가 주기적으로 모아 일괄 삭제

    private final FileStorage fileStorage;
    private final ImageFileRepository imageFileRepository;
    private final ImageFileResponseMapper imageFileResponseMapper;

    // 사용자가 이미지를 선택하는 즉시 STAGED 상태로 DB에 저장
    // Storage 업로드에 실패해도 이미 업로드된 STAGED 상태의 이미지는 삭제되어야 하므로 트랜잭션에서 제외
    public List<ImageFileResponse> uploadImageFiles(List<MultipartFile> imageFiles) {
        validateFiles(imageFiles);

        List<ImageFileResponse> imageFileResponses = new ArrayList<>();

        for (MultipartFile imageFile : imageFiles) {
            String storageKey = fileStorage.upload(imageFile);

            ImageFile saved = imageFileRepository.save(
                    ImageFile.builder()
                             .storageKey(storageKey)
                             .originalName(imageFile.getOriginalFilename())
                             .contentType(imageFile.getContentType())
                             .fileSize(imageFile.getSize())
                             .build()
            );

            imageFileResponses.add(imageFileResponseMapper.toResponse(saved));
        }

        return imageFileResponses;
    }

    // 이미지가 프로필 또는 게시글에 연결될 때 ACTIVE 상태로 변경
    @Transactional
    public List<ImageFileResponse> activeImageFiles(List<Long> imageFileIds) {
        if (CollectionUtils.isEmpty(imageFileIds)) {
            return List.of();
        }

        Set<Long> imageFileIdSet = Set.copyOf(imageFileIds);
        List<ImageFile> imageFiles = imageFileRepository.findAllById(imageFileIdSet);

        if (imageFiles.size() != imageFileIdSet.size()) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }

        imageFiles.forEach(ImageFile::toActive);

        return imageFiles.stream()
                         .map(imageFileResponseMapper::toResponse)
                         .toList();
    }

    // 이미지 변경 시 제외되는 이미지 DELETE 상태로 변경
    @Transactional
    public List<ImageFileResponse> syncImageFiles(List<ImageFile> previousImageFiles, List<Long> nextImageFileIds) {
        List<ImageFileResponse> imageFileResponses = new ArrayList<>();

        Set<Long> nextImageFileIdSet = new LinkedHashSet<>(
                nextImageFileIds != null ? nextImageFileIds : List.of()
        );

        for (ImageFile imageFile : previousImageFiles) {
            if (nextImageFileIdSet.remove(imageFile.getId())) {
                imageFileResponses.add(imageFileResponseMapper.toResponse(imageFile));
            } else {
                imageFile.toDelete();
            }
        }

        imageFileResponses.addAll(activeImageFiles(new ArrayList<>(nextImageFileIdSet)));
        return imageFileResponses;
    }

    // 삭제 이미지 DELETE 상태로 변경
    @Transactional
    public void deleteImages(List<Long> imageFileIds) {
        if (CollectionUtils.isEmpty(imageFileIds)) {
            return;
        }

        List<ImageFile> imageFiles = imageFileRepository.findAllById(imageFileIds);
        imageFiles.forEach(ImageFile::toDelete);
    }

    // TODO : 파일 검증 로직 개선 필요
    private void validateFiles(List<MultipartFile> files) {
        if(CollectionUtils.isEmpty(files)){
            throw new BusinessException(ErrorCode.EMPTY_IMAGE_REQUEST);
        }

        files.forEach(file -> {
            if (file == null || file.isEmpty()) {
                throw new BusinessException(ErrorCode.EMPTY_IMAGE_REQUEST);
            }

            if (!ImageType.isAllowed(file.getContentType())) {
                throw new BusinessException(ErrorCode.INVALID_IMAGE_TYPE);
            }
        });
    }
}