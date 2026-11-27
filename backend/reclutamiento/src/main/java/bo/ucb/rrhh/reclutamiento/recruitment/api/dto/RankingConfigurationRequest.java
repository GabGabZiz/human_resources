package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.util.List;

public record RankingConfigurationRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        @Size(max = 200) String createdBy,
        @DecimalMin("0.0") @DecimalMax("100.0") java.math.BigDecimal strengthThreshold,
        @DecimalMin("0.0") @DecimalMax("100.0") java.math.BigDecimal weaknessThreshold,
        @DecimalMin("0.0") @DecimalMax("100.0") java.math.BigDecimal minimumCompliancePercentage,
        @NotEmpty List<@Valid TrioCriterionRequest> criteria
) {
}
