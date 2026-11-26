package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;

import java.math.BigDecimal;

public record TrioCriterionResponse(
        Long id,
        ProfileArea area,
        String label,
        BigDecimal weight
) {
}
