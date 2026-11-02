package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.DistinctionRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.DistinctionResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.DistinctionService;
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
public class DistinctionController {

    private final DistinctionService distinctionService;

    @PostMapping("/resumes/{resumeId}/distinctions")
    public ResponseEntity<DistinctionResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody DistinctionRequest request
    ) {
        DistinctionResponse distinction = distinctionService.create(resumeId, request);
        return ResponseEntity.created(URI.create("/api/distinctions/" + distinction.id()))
                .body(distinction);
    }

    @GetMapping("/resumes/{resumeId}/distinctions")
    public List<DistinctionResponse> findAllByResume(@PathVariable Long resumeId) {
        return distinctionService.findAllByResume(resumeId);
    }

    @GetMapping("/distinctions/{id}")
    public DistinctionResponse findById(@PathVariable Long id) {
        return distinctionService.findById(id);
    }

    @PutMapping("/distinctions/{id}")
    public DistinctionResponse update(
            @PathVariable Long id,
            @Valid @RequestBody DistinctionRequest request
    ) {
        return distinctionService.update(id, request);
    }

    @DeleteMapping("/distinctions/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        distinctionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
