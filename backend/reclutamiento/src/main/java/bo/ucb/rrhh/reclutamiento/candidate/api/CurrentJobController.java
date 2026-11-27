package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CurrentJobRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CurrentJobResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.CurrentJobService;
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

@RestController
@RequestMapping("/api/resumes/{resumeId}/current-job")
@RequiredArgsConstructor
public class CurrentJobController {

    private final CurrentJobService currentJobService;

    @PostMapping
    public ResponseEntity<CurrentJobResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody CurrentJobRequest request
    ) {
        CurrentJobResponse currentJob = currentJobService.create(resumeId, request);
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resumeId + "/current-job"))
                .body(currentJob);
    }

    @GetMapping
    public CurrentJobResponse findByResume(@PathVariable Long resumeId) {
        return currentJobService.findByResume(resumeId);
    }

    @PutMapping
    public CurrentJobResponse update(
            @PathVariable Long resumeId,
            @Valid @RequestBody CurrentJobRequest request
    ) {
        return currentJobService.update(resumeId, request);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@PathVariable Long resumeId) {
        currentJobService.delete(resumeId);
        return ResponseEntity.noContent().build();
    }
}
