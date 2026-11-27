package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TrioCriterionRequest(
        @NotNull ProfileArea area,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
        @Digits(integer = 3, fraction = 2) BigDecimal weight
) {
}
