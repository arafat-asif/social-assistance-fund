package ke.go.socialassistance.notification;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    java.util.List<NotificationOutbox> findTop20ByStatusOrderByCreatedAtAsc(String status);
}
