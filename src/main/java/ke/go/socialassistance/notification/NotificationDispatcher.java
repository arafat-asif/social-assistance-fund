package ke.go.socialassistance.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NotificationDispatcher {
    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);
    private final NotificationOutboxRepository outbox;
    private final NotificationProvider provider;
    private final boolean enabled;

    public NotificationDispatcher(NotificationOutboxRepository outbox, NotificationProvider provider,
                                  @Value("${app.notifications.enabled:true}") boolean enabled) {
        this.outbox = outbox;
        this.provider = provider;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${app.notifications.poll-delay-ms:5000}")
    public void dispatchPending() {
        if (!enabled) return;
        List<NotificationOutbox> pending = outbox.findTop20ByStatusOrderByCreatedAtAsc("PENDING");
        for (NotificationOutbox item : pending) {
            try {
                if (item.getRecipient() == null || item.getRecipient().isBlank())
                    throw new IllegalStateException("No notification recipient");
                provider.send(item.getEventKey(), item.getChannel(), item.getRecipient(), item.getPayload());
                item.markSent();
            } catch (Exception ex) {
                item.markFailed();
                log.warn("Notification delivery failed: eventKey={}, attempts={}", item.getEventKey(), item.getAttempts());
            }
            outbox.save(item);
        }
    }
}
