package hanshin.home_risk_check.file.repository;

import hanshin.home_risk_check.file.entity.ImageFile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ImageFileRepository extends JpaRepository<ImageFile, Long> {

    // Garbage ImageFile 검색
    List<ImageFile> findByStatusInAndCreatedAtBeforeOrderByIdAsc(
            Collection<ImageFile.Status> statuses,
            LocalDateTime createdAtBefore,
            Pageable pageable
    );

    // Garbage ImageFile 삭제
    @Query("""
            DELETE FROM ImageFile imageFile
            WHERE imageFile.id = :id
            AND imageFile.status IN :status
            """)
    @Modifying(clearAutomatically = true)
    int deleteByIdAndStatusIn(
            @Param("id") Long id,
            @Param("status") Collection<ImageFile.Status> status
    );
}