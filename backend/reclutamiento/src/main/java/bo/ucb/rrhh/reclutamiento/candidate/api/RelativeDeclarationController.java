package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.RelativeDeclarationRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.RelativeDeclarationResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.RelativeDeclarationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RelativeDeclarationController {
    private final RelativeDeclarationService relativeDeclarationService;

    @PostMapping("/resumes/{resumeId}/relative-declarations")
    public ResponseEntity<RelativeDeclarationResponse> create(@PathVariable Long resumeId,
            @Valid @RequestBody RelativeDeclarationRequest request) {
        RelativeDeclarationResponse declaration =
                relativeDeclarationService.create(resumeId, request);
        return ResponseEntity.created(
                URI.create("/api/relative-declarations/" + declaration.id())
        ).body(declaration);
    }

    @GetMapping("/resumes/{resumeId}/relative-declarations")
    public List<RelativeDeclarationResponse> findAllByResume(@PathVariable Long resumeId) {
        return relativeDeclarationService.findAllByResume(resumeId);
    }

    @GetMapping("/relative-declarations/{id}")
    public RelativeDeclarationResponse findById(@PathVariable Long id) {
        return relativeDeclarationService.findById(id);
    }

    @PutMapping("/relative-declarations/{id}")
    public RelativeDeclarationResponse update(@PathVariable Long id,
            @Valid @RequestBody RelativeDeclarationRequest request) {
        return relativeDeclarationService.update(id, request);
    }

    @DeleteMapping("/relative-declarations/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        relativeDeclarationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
