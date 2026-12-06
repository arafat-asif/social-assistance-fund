package ke.go.socialassistance.repository;

import ke.go.socialassistance.domain.WorkflowIdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WorkflowIdempotencyKeyRepository extends JpaRepository<WorkflowIdempotencyKey, Long> {
    Optional<WorkflowIdempotencyKey> findByIdempotencyKey(String key);
}
