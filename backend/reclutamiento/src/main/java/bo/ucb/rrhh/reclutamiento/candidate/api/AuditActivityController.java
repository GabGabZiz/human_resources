package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AuditActivityRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AuditActivityResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.AuditActivityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuditActivityController {

    private final AuditActivityService auditActivityService;

    @PostMapping("/resumes/{resumeId}/audit-activities")
    public ResponseEntity<AuditActivityResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody AuditActivityRequest request
    ) {
        AuditActivityResponse activity = auditActivityService.create(resumeId, request);
        return ResponseEntity.created(URI.create("/api/audit-activities/" + activity.id()))
                .body(activity);
    }

    @GetMapping("/resumes/{resumeId}/audit-activities")
    public List<AuditActivityResponse> findAllByResume(@PathVariable Long resumeId) {
        return auditActivityService.findAllByResume(resumeId);
    }

    @GetMapping("/audit-activities/{id}")
    public AuditActivityResponse findById(@PathVariable Long id) {
        return auditActivityService.findById(id);
    }

    @PutMapping("/audit-activities/{id}")
    public AuditActivityResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AuditActivityRequest request
    ) {
        return auditActivityService.update(id, request);
    }

    @DeleteMapping("/audit-activities/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        auditActivityService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
