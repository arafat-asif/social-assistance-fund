package ke.go.socialassistance.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "workflow_idempotency_keys")
public class WorkflowIdempotencyKey {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;
    @Column(name = "application_id", nullable = false)
    private Integer applicationId;
    @Column(name = "action_name", nullable = false, length = 30)
    private String actionName;
    @Column(name = "created_at", nullable = false)
    private final OffsetDateTime createdAt = OffsetDateTime.now();

    protected WorkflowIdempotencyKey() {
    }

    public WorkflowIdempotencyKey(String key, Integer applicationId, String actionName) {
        this.idempotencyKey = key;
        this.applicationId = applicationId;
        this.actionName = actionName;
    }

    public Integer getApplicationId() {
        return applicationId;
    }

    public String getActionName() {
        return actionName;
    }
}
