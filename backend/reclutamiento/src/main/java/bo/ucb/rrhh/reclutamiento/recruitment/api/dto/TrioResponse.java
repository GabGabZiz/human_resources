package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record TrioResponse(
        Long id,
        Long callId,
        String callTitle,
        OffsetDateTime generationDate,
        String comments,
        int memberCount,
        boolean complete,
        List<TrioItemResponse> items
) {
}
