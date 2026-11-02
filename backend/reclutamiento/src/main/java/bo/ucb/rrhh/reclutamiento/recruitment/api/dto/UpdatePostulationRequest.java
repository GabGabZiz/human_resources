package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdatePostulationRequest(
        @NotBlank @Size(max = 100) String source,
        @DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal rulesScore,
        @Size(max = 10000) String observations
) {
}
