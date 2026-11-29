package cl.duoc.psicoevalua.evaluation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_events")
public class AuditEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Instant occurredAt;
    @Column(nullable = false)
    private Long actorId;
    @Column(nullable = false, length = 32)
    private String action;
    @Column(nullable = false)
    private Long assignmentId;

    protected AuditEvent() {}

    public AuditEvent(Long actorId, String action, Long assignmentId) {
        this.occurredAt = Instant.now();
        this.actorId = actorId;
        this.action = action;
        this.assignmentId = assignmentId;
    }

    public Long getId() { return id; }
    public Instant getOccurredAt() { return occurredAt; }
    public Long getActorId() { return actorId; }
    public String getAction() { return action; }
    public Long getAssignmentId() { return assignmentId; }
}
