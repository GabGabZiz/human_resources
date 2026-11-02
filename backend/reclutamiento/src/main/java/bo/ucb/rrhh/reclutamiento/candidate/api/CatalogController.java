package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CatalogRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CatalogResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.CatalogKind;
import bo.ucb.rrhh.reclutamiento.candidate.application.CatalogService;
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
@RequestMapping("/api/catalogs")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @PostMapping("/{catalog}")
    public ResponseEntity<CatalogResponse> create(
            @PathVariable String catalog,
            @Valid @RequestBody CatalogRequest request
    ) {
        CatalogKind kind = CatalogKind.fromPath(catalog);
        CatalogResponse entry = catalogService.create(kind, request);
        return ResponseEntity
                .created(URI.create("/api/catalogs/" + kind.path() + "/" + entry.id()))
                .body(entry);
    }

    @GetMapping("/{catalog}")
    public List<CatalogResponse> findAll(@PathVariable String catalog) {
        return catalogService.findAll(CatalogKind.fromPath(catalog));
    }

    @PutMapping("/{catalog}/{id}")
    public CatalogResponse update(
            @PathVariable String catalog,
            @PathVariable Long id,
            @Valid @RequestBody CatalogRequest request
    ) {
        return catalogService.update(CatalogKind.fromPath(catalog), id, request);
    }

    @DeleteMapping("/{catalog}/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable String catalog,
            @PathVariable Long id
    ) {
        catalogService.delete(CatalogKind.fromPath(catalog), id);
        return ResponseEntity.noContent().build();
    }
}
