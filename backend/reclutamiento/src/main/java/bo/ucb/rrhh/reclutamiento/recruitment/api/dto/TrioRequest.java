package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TrioRequest(
        @Size(max = 200) String name,
        @Size(max = 10000) String comments,
        TrioStatus status,
        @Size(max = 200) String createdBy,
        Long rankingConfigurationId,
        List<@Valid TrioCriterionRequest> criteria,
        @Size(max = 3) List<@Valid TrioMemberRequest> members
) {
}
