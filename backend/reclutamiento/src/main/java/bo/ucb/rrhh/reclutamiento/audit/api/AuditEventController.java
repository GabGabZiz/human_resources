package bo.ucb.rrhh.reclutamiento.audit.api;

import bo.ucb.rrhh.reclutamiento.audit.api.dto.AuditEventFilterRequest;
import bo.ucb.rrhh.reclutamiento.audit.api.dto.AuditEventResponse;
import bo.ucb.rrhh.reclutamiento.audit.api.dto.AuditEventsResponse;
import bo.ucb.rrhh.reclutamiento.audit.application.AuditEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/audit-events")
@RequiredArgsConstructor
public class AuditEventController {

    private final AuditEventService service;

    @GetMapping
    public AuditEventsResponse search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "200") int size
    ) {
        return service.search(new AuditEventFilterRequest(search, module, status, from, to), size);
    }

    @GetMapping("/{id}")
    public AuditEventResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) AuditEventFilterRequest filter) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=auditoria.csv")
                .body(service.exportCsv(filter));
    }
}
