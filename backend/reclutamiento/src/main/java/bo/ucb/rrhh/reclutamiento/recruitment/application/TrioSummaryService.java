package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrioSummaryService {
    private final TrioService trioService;

    public TrioSummaryResponse summarize(Long trioId) {
        return summarize(trioService.findById(trioId));
    }

    public TrioSummaryResponse summarize(TrioResponse trio) {
        if (trio.items().isEmpty()) {
            return new TrioSummaryResponse(
                    trio.id(), 0, zero(), zero(), zero(), 0,
                    trio.minimumCompliancePercentage(), trio.strengthThreshold(), trio.weaknessThreshold(),
                    List.of(), List.of(), List.of(), List.of(),
                    "La terna todavía no tiene integrantes para calcular su cumplimiento."
            );
        }

        List<BigDecimal> scores = trio.items().stream()
                .map(TrioItemResponse::requirementCompliancePercentage).toList();
        BigDecimal average = average(scores);
        BigDecimal highest = scores.stream().max(BigDecimal::compareTo).orElse(zero())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal lowest = scores.stream().min(BigDecimal::compareTo).orElse(zero())
                .setScale(2, RoundingMode.HALF_UP);
        int compliantMembers = (int) trio.items().stream()
                .filter(TrioItemResponse::mandatoryRequirementsMet)
                .count();

        List<TrioSummaryResponse.MemberSummary> members = trio.items().stream()
                .map(this::memberSummary)
                .toList();
        return new TrioSummaryResponse(
                trio.id(), trio.items().size(), average, highest, lowest, compliantMembers,
                trio.minimumCompliancePercentage(), trio.strengthThreshold(), trio.weaknessThreshold(),
                List.of(), List.of(), List.of(), members,
                narrative(average, compliantMembers, trio.items().size())
        );
    }

    private TrioSummaryResponse.MemberSummary memberSummary(TrioItemResponse item) {
        return new TrioSummaryResponse.MemberSummary(
                item.postulationId(), item.candidateName(), item.requirementCompliancePercentage(),
                item.mandatoryRequirementsMet(), null, null
        );
    }

    private String narrative(
            BigDecimal average,
            int compliantMembers,
            int memberCount
    ) {
        return "La terna alcanza un cumplimiento promedio de requisitos de " + average.toPlainString()
                + "%. " + compliantMembers + " de " + memberCount
                + " integrantes cumplen todos los requisitos indispensables. La completitud general del perfil "
                + "se presenta por separado y no altera este cálculo ni el orden de la terna.";
    }

    private BigDecimal average(List<BigDecimal> values) {
        if (values.isEmpty()) return zero();
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
