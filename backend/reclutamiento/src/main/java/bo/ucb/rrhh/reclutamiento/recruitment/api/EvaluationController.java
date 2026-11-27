package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CandidateEvaluationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.EvaluationsResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdateEvaluationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.application.EvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/evaluations")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;

    @GetMapping
    public EvaluationsResponse findAll() {
        return evaluationService.findAll();
    }

    @PutMapping("/{postulationId}")
    public CandidateEvaluationResponse update(
            @PathVariable Long postulationId,
            @Valid @RequestBody UpdateEvaluationRequest request
    ) {
        return evaluationService.update(postulationId, request);
    }
}
