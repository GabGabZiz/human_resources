package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.PublicationRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.PublicationResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.PublicationService;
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
public class PublicationController {

    private final PublicationService publicationService;

    @PostMapping("/resumes/{resumeId}/publications")
    public ResponseEntity<PublicationResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody PublicationRequest request
    ) {
        PublicationResponse publication = publicationService.create(resumeId, request);
        return ResponseEntity.created(URI.create("/api/publications/" + publication.id()))
                .body(publication);
    }

    @GetMapping("/resumes/{resumeId}/publications")
    public List<PublicationResponse> findAllByResume(@PathVariable Long resumeId) {
        return publicationService.findAllByResume(resumeId);
    }

    @GetMapping("/publications/{id}")
    public PublicationResponse findById(@PathVariable Long id) {
        return publicationService.findById(id);
    }

    @PutMapping("/publications/{id}")
    public PublicationResponse update(
            @PathVariable Long id,
            @Valid @RequestBody PublicationRequest request
    ) {
        return publicationService.update(id, request);
    }

    @DeleteMapping("/publications/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        publicationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
