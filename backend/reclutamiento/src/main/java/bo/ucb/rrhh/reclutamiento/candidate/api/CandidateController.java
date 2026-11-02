package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateResponse;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CreateCandidateRequest;
import bo.ucb.rrhh.reclutamiento.candidate.application.CandidateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;

@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
public class CandidateController {

    private final CandidateService candidateService;

    @PostMapping
    public ResponseEntity<CandidateResponse> create(@Valid @RequestBody CreateCandidateRequest request) {
        CandidateResponse candidate = candidateService.create(request);
        return ResponseEntity
                .created(URI.create("/api/candidates/" + candidate.id()))
                .body(candidate);
    }

    @GetMapping("/{id}")
    public CandidateResponse findById(@PathVariable Long id) {
        return candidateService.findById(id);
    }

    @GetMapping
    public Page<CandidateResponse> findAll(
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return candidateService.findAll(pageable);
    }

    @GetMapping("/search")
    public Page<CandidateResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String documentType,
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return candidateService.search(q, documentType, pageable);
    }

    @PutMapping("/{id}")
    public CandidateResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CreateCandidateRequest request
    ) {
        return candidateService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        candidateService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
