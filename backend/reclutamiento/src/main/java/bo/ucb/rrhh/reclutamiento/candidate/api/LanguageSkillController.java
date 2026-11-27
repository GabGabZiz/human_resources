package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.LanguageSkillRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.LanguageSkillResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.LanguageSkillService;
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
public class LanguageSkillController {

    private final LanguageSkillService languageSkillService;

    @PostMapping("/resumes/{resumeId}/language-skills")
    public ResponseEntity<LanguageSkillResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody LanguageSkillRequest request
    ) {
        LanguageSkillResponse languageSkill = languageSkillService.create(resumeId, request);
        return ResponseEntity
                .created(URI.create("/api/language-skills/" + languageSkill.id()))
                .body(languageSkill);
    }

    @GetMapping("/resumes/{resumeId}/language-skills")
    public List<LanguageSkillResponse> findAllByResume(@PathVariable Long resumeId) {
        return languageSkillService.findAllByResume(resumeId);
    }

    @GetMapping("/language-skills/{id}")
    public LanguageSkillResponse findById(@PathVariable Long id) {
        return languageSkillService.findById(id);
    }

    @PutMapping("/language-skills/{id}")
    public LanguageSkillResponse update(
            @PathVariable Long id,
            @Valid @RequestBody LanguageSkillRequest request
    ) {
        return languageSkillService.update(id, request);
    }

    @DeleteMapping("/language-skills/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        languageSkillService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
