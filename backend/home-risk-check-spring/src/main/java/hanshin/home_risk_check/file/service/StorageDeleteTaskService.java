package hanshin.home_risk_check.file.service;

import hanshin.home_risk_check.file.entity.ImageFile;
import hanshin.home_risk_check.file.entity.StorageDeleteTask;
import hanshin.home_risk_check.file.repository.ImageFileRepository;
import hanshin.home_risk_check.file.repository.StorageDeleteTaskRepository;
import hanshin.home_risk_check.file.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageDeleteTaskService {

    private final StorageDeleteTaskRepository storageDeleteTaskRepository;
    private final ImageFileRepository imageFileRepository;
    private final FileStorage fileStorage;

    // DELETED 또는 STAGED 상태인 ImageFIle 검색 및 삭제 후 StorageDeleteTask 저장
    @Scheduled(cron = "0 0 * * * *", zone = "Asia/Seoul")
    @Transactional
    public void add() {
        List<ImageFile.Status> statuses = List.of(ImageFile.Status.STAGED, ImageFile.Status.DELETED);
        List<StorageDeleteTask> storageDeleteTasks = new ArrayList<>();

        List<ImageFile> garbageImageFiles =
                imageFileRepository.findByStatusInAndCreatedAtBeforeOrderByIdAsc(
                        statuses,
                        LocalDateTime.now().minusHours(24),
                        PageRequest.of(0, 500)
        );

        if (garbageImageFiles.isEmpty()) {
            return;
        }

        for (ImageFile imageFile : garbageImageFiles) {
            int i = imageFileRepository.deleteByIdAndStatusIn(imageFile.getId(), statuses);
            if (i == 1) {
                storageDeleteTasks.add(new StorageDeleteTask(imageFile.getStorageKey()));
            }
        }

        storageDeleteTaskRepository.saveAll(storageDeleteTasks);

        log.info("이미지 {}건 삭제 작업 등록", storageDeleteTasks.size());
    }

    // TODO : 커넥션 풀 고갈 방지를 위한 설계 검토
    // PENDING 상태인 StorageDeleteTask 검색 후 ImageFile 및 이미지 물리 삭제
    @Scheduled(fixedDelay = 60_000, zone = "Asia/Seoul")
    @Transactional
    public void delete() {
        List<StorageDeleteTask> readyTasks = storageDeleteTaskRepository.findExecutableStorageDeleteTasks(
                StorageDeleteTask.Status.PENDING,
                LocalDateTime.now(),
                PageRequest.of(0, 500)
        );

        if(readyTasks.isEmpty()) {
            return;
        }

        List<StorageDeleteTask> completedTasks = new ArrayList<>();

        for (StorageDeleteTask readyTask : readyTasks) {
            try {
                fileStorage.delete(readyTask.getStorageKey());
                completedTasks.add(readyTask);
            } catch (Exception e) {
                readyTask.recordFail();
                if (readyTask.getStatus() == StorageDeleteTask.Status.FAILED) {
                    log.error("[영구 삭제 실패] 최대 재시도 초과 - taskId: {}, key: {}, reason: {}",
                            readyTask.getId(), readyTask.getStorageKey(), e.getMessage());
                } else {
                    log.warn("[삭제 재시도 예약] 횟수: {}/5, 다음 실행: {} - key: {}",
                            readyTask.getRetryCount(), readyTask.getNextRetryAt(), readyTask.getStorageKey());
                }
            }
        }

        storageDeleteTaskRepository.deleteAllInBatch(completedTasks);
    }
}