package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.TeachingExperienceRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.TeachingExperienceResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.TeachingExperienceService;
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
public class TeachingExperienceController {

    private final TeachingExperienceService teachingExperienceService;

    @PostMapping("/resumes/{resumeId}/teaching-experiences")
    public ResponseEntity<TeachingExperienceResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody TeachingExperienceRequest request
    ) {
        TeachingExperienceResponse experience = teachingExperienceService.create(resumeId, request);
        return ResponseEntity
                .created(URI.create("/api/teaching-experiences/" + experience.id()))
                .body(experience);
    }

    @GetMapping("/resumes/{resumeId}/teaching-experiences")
    public List<TeachingExperienceResponse> findAllByResume(@PathVariable Long resumeId) {
        return teachingExperienceService.findAllByResume(resumeId);
    }

    @GetMapping("/teaching-experiences/{id}")
    public TeachingExperienceResponse findById(@PathVariable Long id) {
        return teachingExperienceService.findById(id);
    }

    @PutMapping("/teaching-experiences/{id}")
    public TeachingExperienceResponse update(
            @PathVariable Long id,
            @Valid @RequestBody TeachingExperienceRequest request
    ) {
        return teachingExperienceService.update(id, request);
    }

    @DeleteMapping("/teaching-experiences/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        teachingExperienceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
