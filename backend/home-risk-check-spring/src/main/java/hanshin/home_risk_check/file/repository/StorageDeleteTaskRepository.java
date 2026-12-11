package hanshin.home_risk_check.file.repository;

import hanshin.home_risk_check.file.entity.StorageDeleteTask;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface StorageDeleteTaskRepository extends JpaRepository<StorageDeleteTask, Long> {

    @Query("""
            SELECT task
            FROM StorageDeleteTask task
            WHERE task.status = :status AND task.nextRetryAt <= :now
            ORDER BY task.nextRetryAt, task.id
            """)
    List<StorageDeleteTask> findExecutableStorageDeleteTasks(
            @Param("status") StorageDeleteTask.Status status,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );
}