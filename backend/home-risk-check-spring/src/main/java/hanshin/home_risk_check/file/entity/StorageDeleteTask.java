package hanshin.home_risk_check.file.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(
        name = "storage_delete_task",
        indexes = @Index(columnList = "status, next_retry_at")
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class StorageDeleteTask {

    public static final int MAX_ATTEMPTS = 5;

    public enum Status {
        PENDING,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "storage_key", nullable = false, updatable = false, length = 512)
    private String storageKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_retry_at", nullable = false)
    private LocalDateTime nextRetryAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public StorageDeleteTask(String storageKey) {
        this.storageKey = storageKey;
        this.status = Status.PENDING;
        this.retryCount = 0;
        this.nextRetryAt = LocalDateTime.now();
    }

    public void recordFail() {
        if (status == Status.FAILED) {
            return;
        }

        if (++retryCount >= MAX_ATTEMPTS) {
            status = Status.FAILED;
            return;
        }

        long delayMinutes = (long) Math.pow(2, retryCount - 1);
        nextRetryAt = LocalDateTime.now().plusMinutes(delayMinutes);
    }
}