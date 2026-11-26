package bo.ucb.rrhh.reclutamiento.audit.application;

import bo.ucb.rrhh.reclutamiento.audit.api.dto.AuditEventFilterRequest;
import bo.ucb.rrhh.reclutamiento.audit.api.dto.AuditEventResponse;
import bo.ucb.rrhh.reclutamiento.audit.api.dto.AuditEventsResponse;
import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEvent;
import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEventStatus;
import bo.ucb.rrhh.reclutamiento.audit.repository.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditEventService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/La_Paz");
    private static final int MAX_PAGE_SIZE = 500;
    private static final int MAX_EXPORT_SIZE = 10_000;

    private final AuditEventRepository repository;

    @Transactional
    public void record(AuditEvent event) {
        AuditEvent saved = repository.save(event);
        log.info(
                "AUDIT id={} requestId={} user={} action={} module={} status={} httpStatus={} path={} durationMs={}",
                saved.getId(), saved.getRequestId(), saved.getUsername(), saved.getAction(), saved.getModule(),
                saved.getStatus(), saved.getHttpStatus(), saved.getRequestPath(), saved.getDurationMs()
        );
    }

    @Transactional(readOnly = true)
    public AuditEventsResponse search(AuditEventFilterRequest filter, int size) {
        validateFilter(filter);
        int boundedSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        Page<AuditEvent> page = repository.findAll(
                specification(filter),
                PageRequest.of(0, boundedSize, Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")))
        );
        return new AuditEventsResponse(
                page.getContent().stream().map(AuditEventResponse::from).toList(),
                page.getTotalElements()
        );
    }

    @Transactional(readOnly = true)
    public AuditEventResponse findById(Long id) {
        return repository.findById(id)
                .map(AuditEventResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento de auditoría no encontrado"));
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(AuditEventFilterRequest filter) {
        validateFilter(filter);
        List<AuditEvent> events = repository.findAll(
                specification(filter),
                PageRequest.of(0, MAX_EXPORT_SIZE, Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")))
        ).getContent();
        StringBuilder csv = new StringBuilder("ID,Fecha,Usuario,Acción,Módulo,Entidad,ID entidad,Resultado,Método,Estado HTTP,Solicitud,IP,Duración ms\r\n");
        events.forEach(event -> {
            AuditEventResponse response = AuditEventResponse.from(event);
            csv.append(csv(event.getId())).append(',')
                    .append(csv(event.getOccurredAt())).append(',')
                    .append(csv(event.getUsername())).append(',')
                    .append(csv(response.action())).append(',')
                    .append(csv(event.getModule())).append(',')
                    .append(csv(event.getEntityType())).append(',')
                    .append(csv(event.getEntityId())).append(',')
                    .append(csv(event.getStatus().name().toLowerCase(Locale.ROOT))).append(',')
                    .append(csv(event.getHttpMethod())).append(',')
                    .append(csv(event.getHttpStatus())).append(',')
                    .append(csv(event.getRequestId())).append(',')
                    .append(csv(event.getIpMasked())).append(',')
                    .append(csv(event.getDurationMs())).append("\r\n");
        });
        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private Specification<AuditEvent> specification(AuditEventFilterRequest filter) {
        AuditEventFilterRequest value = filter == null
                ? new AuditEventFilterRequest(null, null, null, null, null)
                : filter;
        Specification<AuditEvent> specification = (root, query, criteria) -> criteria.conjunction();
        if (hasText(value.search())) {
            String term = "%" + value.search().trim().toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, query, criteria) -> criteria.or(
                    criteria.like(criteria.lower(root.<String>get("username")), term),
                    criteria.like(criteria.lower(root.<String>get("action")), term),
                    criteria.like(criteria.lower(root.<String>get("module")), term),
                    criteria.like(criteria.lower(root.<String>get("entityType")), term),
                    criteria.like(criteria.lower(root.<String>get("entityId")), term),
                    criteria.like(criteria.lower(root.<String>get("requestId")), term),
                    criteria.like(criteria.lower(root.<String>get("requestPath")), term)
            ));
        }
        if (hasText(value.module()) && !"all".equalsIgnoreCase(value.module())) {
            String module = value.module().trim().toLowerCase(Locale.ROOT);
            specification = specification.and((root, query, criteria) ->
                    criteria.equal(criteria.lower(root.<String>get("module")), module));
        }
        AuditEventStatus status = parseStatus(value.status());
        if (status != null) {
            specification = specification.and((root, query, criteria) ->
                    criteria.equal(root.get("status"), status));
        }
        if (value.from() != null) {
            OffsetDateTime from = value.from().atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();
            specification = specification.and((root, query, criteria) ->
                    criteria.greaterThanOrEqualTo(root.get("occurredAt"), from));
        }
        if (value.to() != null) {
            OffsetDateTime exclusiveTo = value.to().plusDays(1).atStartOfDay(BUSINESS_ZONE).toOffsetDateTime();
            specification = specification.and((root, query, criteria) ->
                    criteria.lessThan(root.get("occurredAt"), exclusiveTo));
        }
        return specification;
    }

    private void validateFilter(AuditEventFilterRequest filter) {
        if (filter != null && filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final"
            );
        }
    }

    private AuditEventStatus parseStatus(String value) {
        if (!hasText(value) || "all".equalsIgnoreCase(value)) return null;
        try {
            return AuditEventStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado de auditoría no es válido");
        }
    }

    private String csv(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return '"' + text.replace("\"", "\"\"") + '"';
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
