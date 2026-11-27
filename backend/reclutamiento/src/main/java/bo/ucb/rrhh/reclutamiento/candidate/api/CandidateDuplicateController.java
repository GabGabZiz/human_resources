package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateDuplicateResponse;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResolveCandidateDuplicateRequest;
import bo.ucb.rrhh.reclutamiento.candidate.application.CandidateDuplicateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/candidates/duplicates")
@RequiredArgsConstructor
public class CandidateDuplicateController {

    private final CandidateDuplicateService duplicateService;

    @GetMapping
    public List<CandidateDuplicateResponse> findAll(
            @RequestParam(required = false) Long candidateId
    ) {
        return duplicateService.findAll(candidateId);
    }

    @PostMapping("/{id}/resolve")
    public CandidateDuplicateResponse resolve(
            @PathVariable Long id,
            @Valid @RequestBody ResolveCandidateDuplicateRequest request
    ) {
        return duplicateService.resolve(id, request);
    }
}
