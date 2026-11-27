package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DocumentTypeRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DocumentTypeResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.DocumentTypeService;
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
@RequestMapping("/api/document-types")
@RequiredArgsConstructor
public class DocumentTypeController {

    private final DocumentTypeService documentTypeService;

    @PostMapping
    public ResponseEntity<DocumentTypeResponse> create(@Valid @RequestBody DocumentTypeRequest request) {
        DocumentTypeResponse type = documentTypeService.create(request);
        return ResponseEntity.created(URI.create("/api/document-types/" + type.id())).body(type);
    }

    @GetMapping
    public List<DocumentTypeResponse> findAll() {
        return documentTypeService.findAll();
    }

    @GetMapping("/{id}")
    public DocumentTypeResponse findById(@PathVariable Long id) {
        return documentTypeService.findById(id);
    }

    @PutMapping("/{id}")
    public DocumentTypeResponse update(
            @PathVariable Long id,
            @Valid @RequestBody DocumentTypeRequest request
    ) {
        return documentTypeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentTypeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
