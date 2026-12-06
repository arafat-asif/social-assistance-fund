package ke.go.socialassistance.notification;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "notification_outbox")
public class NotificationOutbox {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "application_id", nullable = false)
    private Integer applicationId;
    @Column(name = "event_key", nullable = false, unique = true, length = 120)
    private String eventKey;
    @Column(nullable = false, length = 20)
    private String channel;
    @Column(length = 255)
    private String recipient;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private Map<String, Object> payload;
    @Column(nullable = false, length = 20)
    private String status = "PENDING";
    @Column(nullable = false)
    private int attempts = 0;
    @Column(name = "created_at", nullable = false)
    private final OffsetDateTime createdAt = OffsetDateTime.now();
    @Column(name = "sent_at")
    private OffsetDateTime sentAt;

    protected NotificationOutbox() {
    }

    public NotificationOutbox(Integer applicationId, String eventKey, String channel, String recipient, Map<String, Object> payload) {
        this.applicationId = applicationId;
        this.eventKey = eventKey;
        this.channel = channel;
        this.recipient = recipient;
        this.payload = payload;
    }

    public Long getId() {
        return id;
    }

    public String getEventKey() {
        return eventKey;
    }

    public String getChannel() {
        return channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public int getAttempts() {
        return attempts;
    }

    public void markSent() {
        this.status = "SENT";
        this.sentAt = OffsetDateTime.now();
    }

    public void markFailed() {
        this.attempts++;
        if (this.attempts >= 5) this.status = "FAILED";
    }
}
