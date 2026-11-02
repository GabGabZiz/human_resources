package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TrioItemRequest(
        @NotNull Long postulationId,
        @NotNull @DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal score,
        @Size(max = 10000) String comment
) {
}
