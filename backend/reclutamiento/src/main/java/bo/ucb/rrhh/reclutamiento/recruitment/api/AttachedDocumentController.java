package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AttachedDocumentRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AttachedDocumentResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.AttachedDocumentService;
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
public class AttachedDocumentController {

    private final AttachedDocumentService documentService;

    @PostMapping("/postulations/{postulationId}/documents")
    public ResponseEntity<AttachedDocumentResponse> create(
            @PathVariable Long postulationId,
            @Valid @RequestBody AttachedDocumentRequest request
    ) {
        AttachedDocumentResponse document = documentService.create(postulationId, request);
        return ResponseEntity.created(URI.create("/api/documents/" + document.id())).body(document);
    }

    @GetMapping("/postulations/{postulationId}/documents")
    public List<AttachedDocumentResponse> findAllByPostulation(@PathVariable Long postulationId) {
        return documentService.findAllByPostulation(postulationId);
    }

    @GetMapping("/documents/{id}")
    public AttachedDocumentResponse findById(@PathVariable Long id) {
        return documentService.findById(id);
    }

    @PutMapping("/documents/{id}")
    public AttachedDocumentResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AttachedDocumentRequest request
    ) {
        return documentService.update(id, request);
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
