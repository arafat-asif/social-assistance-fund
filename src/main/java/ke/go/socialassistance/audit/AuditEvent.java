package ke.go.socialassistance.audit;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "application_audit_events", indexes = @Index(name = "ix_audit_application_time", columnList = "application_id,occurred_at"))
public class AuditEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "application_id", nullable = false)
    private Integer applicationId;
    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;
    @Column(name = "actor_username", nullable = false, length = 100)
    private String actorUsername;
    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;
    @Column(name = "previous_status", length = 32)
    private String previousStatus;
    @Column(name = "new_status", length = 32)
    private String newStatus;
    @Column(length = 1000)
    private String reason;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details_json", columnDefinition = "json")
    private Map<String, Object> detailsJson;

    protected AuditEvent() {
    }

    public AuditEvent(Integer applicationId, String eventType, String actorUsername, String previousStatus, String newStatus, String reason) {
        this.applicationId = applicationId;
        this.eventType = eventType;
        this.actorUsername = actorUsername;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.occurredAt = OffsetDateTime.now();
    }

    public AuditEvent(Integer applicationId, String eventType, String actorUsername, String previousStatus, String newStatus, String reason, Map<String, Object> detailsJson) {
        this(applicationId, eventType, actorUsername, previousStatus, newStatus, reason);
        this.detailsJson = detailsJson;
    }
}
