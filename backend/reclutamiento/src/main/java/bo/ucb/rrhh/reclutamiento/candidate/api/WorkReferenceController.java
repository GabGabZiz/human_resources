package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.WorkReferenceRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.WorkReferenceResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.WorkReferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorkReferenceController {
    private final WorkReferenceService workReferenceService;

    @PostMapping("/resumes/{resumeId}/work-references")
    public ResponseEntity<WorkReferenceResponse> create(@PathVariable Long resumeId,
            @Valid @RequestBody WorkReferenceRequest request) {
        WorkReferenceResponse reference = workReferenceService.create(resumeId, request);
        return ResponseEntity.created(URI.create("/api/work-references/" + reference.id()))
                .body(reference);
    }

    @GetMapping("/resumes/{resumeId}/work-references")
    public List<WorkReferenceResponse> findAllByResume(@PathVariable Long resumeId) {
        return workReferenceService.findAllByResume(resumeId);
    }

    @GetMapping("/work-references/{id}")
    public WorkReferenceResponse findById(@PathVariable Long id) {
        return workReferenceService.findById(id);
    }

    @PutMapping("/work-references/{id}")
    public WorkReferenceResponse update(@PathVariable Long id,
            @Valid @RequestBody WorkReferenceRequest request) {
        return workReferenceService.update(id, request);
    }

    @DeleteMapping("/work-references/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        workReferenceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
