package ke.go.socialassistance.notification;

/**
 * Adapter boundary for email/SMS delivery; provider calls must happen outside the decision transaction.
 */

import java.util.Map;

public interface NotificationProvider {
    void send(String idempotencyKey, String channel, String recipient, Map<String, Object> payload);
}
