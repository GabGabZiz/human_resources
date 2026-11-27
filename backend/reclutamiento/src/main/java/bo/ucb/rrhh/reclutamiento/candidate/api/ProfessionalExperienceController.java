package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ProfessionalExperienceRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ProfessionalExperienceResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.ProfessionalExperienceService;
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
public class ProfessionalExperienceController {

    private final ProfessionalExperienceService professionalExperienceService;

    @PostMapping("/resumes/{resumeId}/professional-experiences")
    public ResponseEntity<ProfessionalExperienceResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody ProfessionalExperienceRequest request
    ) {
        ProfessionalExperienceResponse experience =
                professionalExperienceService.create(resumeId, request);
        return ResponseEntity
                .created(URI.create("/api/professional-experiences/" + experience.id()))
                .body(experience);
    }

    @GetMapping("/resumes/{resumeId}/professional-experiences")
    public List<ProfessionalExperienceResponse> findAllByResume(@PathVariable Long resumeId) {
        return professionalExperienceService.findAllByResume(resumeId);
    }

    @GetMapping("/professional-experiences/{id}")
    public ProfessionalExperienceResponse findById(@PathVariable Long id) {
        return professionalExperienceService.findById(id);
    }

    @PutMapping("/professional-experiences/{id}")
    public ProfessionalExperienceResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ProfessionalExperienceRequest request
    ) {
        return professionalExperienceService.update(id, request);
    }

    @DeleteMapping("/professional-experiences/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        professionalExperienceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
