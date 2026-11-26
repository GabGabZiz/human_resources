package bo.ucb.rrhh.reclutamiento.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Entity
@Table(name = "audit_event")
@Getter
@NoArgsConstructor
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_audit_event", updatable = false)
    private Long id;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private OffsetDateTime occurredAt;

    @Column(nullable = false, length = 100, updatable = false)
    private String username;

    @Column(nullable = false, length = 180, updatable = false)
    private String action;

    @Column(nullable = false, length = 100, updatable = false)
    private String module;

    @Column(name = "entity_type", length = 100, updatable = false)
    private String entityType;

    @Column(name = "entity_id", length = 120, updatable = false)
    private String entityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 20, updatable = false)
    private AuditEventStatus status;

    @Column(name = "http_method", nullable = false, length = 10, updatable = false)
    private String httpMethod;

    @Column(name = "http_status", nullable = false, updatable = false)
    private short httpStatus;

    @Column(name = "request_path", nullable = false, length = 500, updatable = false)
    private String requestPath;

    @Column(name = "query_string", length = 1000, updatable = false)
    private String queryString;

    @Column(name = "request_id", nullable = false, length = 64, updatable = false)
    private String requestId;

    @Column(name = "ip_masked", length = 100, updatable = false)
    private String ipMasked;

    @Column(columnDefinition = "text", updatable = false)
    private String context;

    @Column(name = "duration_ms", nullable = false, updatable = false)
    private long durationMs;

    public AuditEvent(
            OffsetDateTime occurredAt,
            String username,
            String action,
            String module,
            String entityType,
            String entityId,
            AuditEventStatus status,
            String httpMethod,
            int httpStatus,
            String requestPath,
            String queryString,
            String requestId,
            String ipMasked,
            String context,
            long durationMs
    ) {
        this.occurredAt = occurredAt;
        this.username = username;
        this.action = action;
        this.module = module;
        this.entityType = entityType;
        this.entityId = entityId;
        this.status = status;
        this.httpMethod = httpMethod;
        this.httpStatus = (short) httpStatus;
        this.requestPath = requestPath;
        this.queryString = queryString;
        this.requestId = requestId;
        this.ipMasked = ipMasked;
        this.context = context;
        this.durationMs = durationMs;
    }
}
