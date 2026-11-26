package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Map;

public record UpdateEvaluationRequest(
        @NotNull Map<@Size(max = 40) String,
                @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
                @Digits(integer = 3, fraction = 2) BigDecimal> scores,
        @Size(max = 10000) String comment,
        @Size(max = 200) String evaluator,
        @NotNull EvaluationStatus status
) {
}
