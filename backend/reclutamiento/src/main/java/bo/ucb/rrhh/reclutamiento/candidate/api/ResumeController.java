package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.ResumeService;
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
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/candidates/{candidateId}/resumes")
    public ResponseEntity<ResumeResponse> create(
            @PathVariable Long candidateId,
            @Valid @RequestBody ResumeRequest request
    ) {
        ResumeResponse resume = resumeService.create(candidateId, request);
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @GetMapping("/candidates/{candidateId}/resumes")
    public List<ResumeResponse> findAllByCandidate(@PathVariable Long candidateId) {
        return resumeService.findAllByCandidate(candidateId);
    }

    @GetMapping("/resumes/{id}")
    public ResumeResponse findById(@PathVariable Long id) {
        return resumeService.findById(id);
    }

    @PutMapping("/resumes/{id}")
    public ResumeResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ResumeRequest request
    ) {
        return resumeService.update(id, request);
    }

    @DeleteMapping("/resumes/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        resumeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
