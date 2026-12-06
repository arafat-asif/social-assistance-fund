package ke.go.socialassistance.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class StubNotificationProvider implements NotificationProvider {
    private static final Logger log = LoggerFactory.getLogger(StubNotificationProvider.class);

    @Override
    public void send(String idempotencyKey, String channel, String recipient, Map<String, Object> payload) {
        // Deliberately do not log recipient, payload, telephone numbers or other applicant data.
        log.info("Notification provider stub invoked: eventKey={}, channel={}, recipientPresent={}", idempotencyKey, channel, recipient != null && !recipient.isBlank());
    }
}
