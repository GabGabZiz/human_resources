package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AffiliationRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AffiliationResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.AffiliationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AffiliationController {
    private final AffiliationService affiliationService;

    @PostMapping("/resumes/{resumeId}/affiliations")
    public ResponseEntity<AffiliationResponse> create(@PathVariable Long resumeId,
            @Valid @RequestBody AffiliationRequest request) {
        AffiliationResponse affiliation = affiliationService.create(resumeId, request);
        return ResponseEntity.created(URI.create("/api/affiliations/" + affiliation.id()))
                .body(affiliation);
    }

    @GetMapping("/resumes/{resumeId}/affiliations")
    public List<AffiliationResponse> findAllByResume(@PathVariable Long resumeId) {
        return affiliationService.findAllByResume(resumeId);
    }

    @GetMapping("/affiliations/{id}")
    public AffiliationResponse findById(@PathVariable Long id) {
        return affiliationService.findById(id);
    }

    @PutMapping("/affiliations/{id}")
    public AffiliationResponse update(@PathVariable Long id,
            @Valid @RequestBody AffiliationRequest request) {
        return affiliationService.update(id, request);
    }

    @DeleteMapping("/affiliations/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        affiliationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
