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
public class TraceEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant eventTime;

    @Column(nullable = false, length = 254)
    private String username;

    @Column(nullable = false, length = 4000)
    private String action;

    protected TraceEvent() {}

    public TraceEvent(Instant eventTime, String username, String action) {
        this.eventTime = eventTime;
        this.username = username;
        this.action = action;
    }

    public Instant getEventTime() { return eventTime; }
    public String getUsername() { return username; }
    public String getAction() { return action; }
}
