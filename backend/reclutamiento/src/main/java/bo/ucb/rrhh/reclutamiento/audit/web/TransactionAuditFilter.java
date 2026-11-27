package bo.ucb.rrhh.reclutamiento.audit.web;

import bo.ucb.rrhh.reclutamiento.audit.application.AuditEventService;
import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEvent;
import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEventStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionAuditFilter extends OncePerRequestFilter {

    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    private static final Pattern NUMERIC_SEGMENT = Pattern.compile("(?:^|/)(\\d+)(?:/|$)");
    private static final String REQUEST_ID_HEADER = "X-Request-Id";

    private final AuditEventService service;

    @Value("${app.security.enabled:false}")
    private boolean securityEnabled;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/")
                || "OPTIONS".equalsIgnoreCase(request.getMethod())
                || path.startsWith("/api-docs")
                || path.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long started = System.nanoTime();
        String requestId = requestId(request);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        Throwable failure = null;
        try {
            filterChain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException exception) {
            failure = exception;
            throw exception;
        } finally {
            long durationMs = Math.max(0, (System.nanoTime() - started) / 1_000_000);
            int httpStatus = failure == null ? response.getStatus() : Math.max(500, response.getStatus());
            try {
                service.record(toEvent(request, response, requestId, httpStatus, durationMs, failure));
            } catch (RuntimeException auditFailure) {
                log.error("No fue posible persistir el evento de auditoría {}", requestId, auditFailure);
            }
        }
    }

    private AuditEvent toEvent(
            HttpServletRequest request,
            HttpServletResponse response,
            String requestId,
            int httpStatus,
            long durationMs,
            Throwable failure
    ) {
        String path = truncate(request.getRequestURI(), 500);
        Resource resource = resource(path);
        String entityId = entityId(path, response.getHeader("Location"));
        String context = request.getMethod() + " " + path
                + " finalizó con HTTP " + httpStatus + " en " + durationMs + " ms"
                + (failure == null ? "" : ": " + failure.getClass().getSimpleName());
        return new AuditEvent(
                OffsetDateTime.now(),
                username(request),
                action(request.getMethod(), path, resource.entity(), entityId, httpStatus),
                resource.module(),
                resource.entity(),
                entityId,
                status(httpStatus),
                truncate(request.getMethod().toUpperCase(Locale.ROOT), 10),
                httpStatus,
                path,
                sanitizedQuery(request.getQueryString()),
                requestId,
                maskedIp(request),
                truncate(context, 2_000),
                durationMs
        );
    }

    Resource resource(String path) {
        if (contains(path, "/audit-events")) return new Resource("Auditoría", "Evento de auditoría");
        if (contains(path, "/auth")) return new Resource("Autenticacion", "Sesión");
        if (contains(path, "/setup", "/users")) return new Resource("Control de acceso", "Usuario");
        if (contains(path, "/user-types")) return new Resource("Control de acceso", "Rol de usuario");
        if (contains(path, "/call-catalogs/subjects")) return new Resource("Asignaturas", "Asignatura");
        if (contains(path, "/call-catalogs/departments")) return new Resource("Asignaturas", "Carrera");
        if (contains(path, "/calls")) {
            if (contains(path, "/postulations")) return new Resource("Postulaciones", "Postulación");
            if (contains(path, "/trios")) return new Resource("Ternas", "Terna");
            return new Resource("Convocatorias", "Convocatoria");
        }
        if (contains(path, "/evaluations")) return new Resource("Evaluaciones", "Evaluación");
        if (contains(path, "/ranking-configurations")) return new Resource("Evaluaciones", "Configuración de ponderación");
        if (path.matches("^/api/trios/\\d+/items$")) return new Resource("Ternas", "Integrante de terna");
        if (contains(path, "/trio-items")) return new Resource("Ternas", "Integrante de terna");
        if (contains(path, "/trios")) return new Resource("Ternas", "Terna");
        if (contains(path, "/tags")) return new Resource("Postulaciones", "Etiqueta");
        if (contains(path, "/candidate-documents")
                || (contains(path, "/candidates") && contains(path, "/documents"))) {
            return new Resource("Candidatos", "Documento de respaldo");
        }
        if (contains(path, "/documents")) return new Resource("Postulaciones", "Documento adjunto");
        if (contains(path, "/postulations")) return new Resource("Postulaciones", "Postulación");
        if (contains(path, "/candidates/duplicates")) return new Resource("Candidatos", "Candidato duplicado");
        if (contains(path, "/candidates") && !contains(path, "/resumes")) return new Resource("Candidatos", "Candidato");
        if (contains(path, "/academic-grades")) return new Resource("Hojas de vida", "Formación académica");
        if (contains(path, "/language-skills")) return new Resource("Hojas de vida", "Idioma");
        if (contains(path, "/professional-experiences")) return new Resource("Hojas de vida", "Experiencia profesional");
        if (contains(path, "/teaching-experiences")) return new Resource("Hojas de vida", "Experiencia docente");
        if (contains(path, "/courses-taught")) return new Resource("Hojas de vida", "Curso dictado");
        if (contains(path, "/publications")) return new Resource("Hojas de vida", "Publicación");
        if (contains(path, "/distinctions")) return new Resource("Hojas de vida", "Distinción");
        if (contains(path, "/affiliations")) return new Resource("Hojas de vida", "Afiliación");
        if (contains(path, "/work-references")) return new Resource("Hojas de vida", "Referencia laboral");
        if (contains(path, "/relative-declarations")) return new Resource("Hojas de vida", "Declaración familiar");
        if (contains(path, "/audit-activities")) return new Resource("Hojas de vida", "Actividad de auditoría");
        if (contains(path, "/current-job")) return new Resource("Hojas de vida", "Empleo actual");
        if (contains(path, "/resumes")) return new Resource("Hojas de vida", "Hoja de vida");
        if (contains(path, "/reports")) return new Resource("Dashboard", "Reporte de reclutamiento");
        if (contains(path, "/catalogs")) return new Resource("Catálogos", "Catálogo de hoja de vida");
        if (contains(path, "/document-types")) return new Resource("Catálogos", "Tipo de documento");
        return new Resource("Auditoría", "Recurso API");
    }

    String action(String method, String path, String entity) {
        return action(method, path, entity, entityId(path, null), 200);
    }

    String action(String method, String path, String entity, String entityId, int httpStatus) {
        return AuditActionDescriptions.describe(method, path, entity, entityId, httpStatus);
    }

    private String entityId(String path, String location) {
        String source = location == null || location.isBlank() ? path : location;
        Matcher matcher = NUMERIC_SEGMENT.matcher(source);
        String last = null;
        while (matcher.find()) last = matcher.group(1);
        return last;
    }

    private AuditEventStatus status(int httpStatus) {
        if (httpStatus >= 500) return AuditEventStatus.ERROR;
        if (httpStatus >= 400) return AuditEventStatus.WARNING;
        return AuditEventStatus.SUCCESS;
    }

    String username(HttpServletRequest request) {
        Object authenticatedUsername = request.getAttribute(AuditRequestAttributes.AUTHENTICATED_USERNAME);
        if (authenticatedUsername instanceof String value && !value.isBlank()) {
            return truncate(value.trim(), 100);
        }
        String principal = Optional.ofNullable(request.getUserPrincipal())
                .map(Principal::getName)
                .filter(value -> !value.isBlank())
                .orElse(null);
        if (principal != null) return truncate(principal, 100);
        if (!securityEnabled) {
            String developmentUser = request.getHeader("X-Audit-User");
            if (developmentUser != null && !developmentUser.isBlank()) return truncate(developmentUser.trim(), 100);
        }
        return securityEnabled ? "unknown" : "anonymous";
    }

    private String requestId(HttpServletRequest request) {
        String supplied = request.getHeader(REQUEST_ID_HEADER);
        if (supplied != null && SAFE_REQUEST_ID.matcher(supplied).matches()) return supplied;
        return UUID.randomUUID().toString();
    }

    private String maskedIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded == null || forwarded.isBlank()
                ? request.getRemoteAddr()
                : forwarded.split(",", 2)[0].trim();
        if (ip == null || ip.isBlank()) return null;
        String[] ipv4 = ip.split("\\.");
        if (ipv4.length == 4 && Arrays.stream(ipv4).allMatch(part -> part.matches("\\d{1,3}"))) {
            return ipv4[0] + "." + ipv4[1] + "." + ipv4[2] + ".***";
        }
        int separator = ip.lastIndexOf(':');
        return separator > 0 ? truncate(ip.substring(0, separator) + ":***", 100) : "***";
    }

    private String sanitizedQuery(String query) {
        if (query == null || query.isBlank()) return null;
        String redacted = query.replaceAll(
                "(?i)(password|token|secret|authorization)=[^&]*",
                "$1=***"
        );
        return truncate(redacted, 1_000);
    }

    private boolean contains(String value, String... fragments) {
        return Arrays.stream(fragments).anyMatch(value::contains);
    }

    private String truncate(String value, int maximum) {
        if (value == null || value.length() <= maximum) return value;
        return value.substring(0, maximum);
    }

    record Resource(String module, String entity) {
    }
}
