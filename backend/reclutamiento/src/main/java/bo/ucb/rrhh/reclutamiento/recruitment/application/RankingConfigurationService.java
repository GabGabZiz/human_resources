package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.RankingConfigurationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.RankingConfigurationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCriterionRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCriterionResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.RankingConfiguration;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.RankingConfigurationCriterion;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.RankingConfigurationCriterionRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.RankingConfigurationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RankingConfigurationService {
    private static final BigDecimal REQUIRED_TOTAL = new BigDecimal("100.00");
    public static final BigDecimal DEFAULT_STRENGTH_THRESHOLD = new BigDecimal("80.00");
    public static final BigDecimal DEFAULT_WEAKNESS_THRESHOLD = new BigDecimal("60.00");
    public static final BigDecimal DEFAULT_MINIMUM_COMPLIANCE = new BigDecimal("70.00");

    private final RankingConfigurationRepository configurationRepository;
    private final RankingConfigurationCriterionRepository criterionRepository;

    public List<RankingConfigurationResponse> findAll() {
        return configurationRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public RankingConfigurationResponse findById(Long id) {
        return toResponse(requireConfiguration(id));
    }

    @Transactional
    public RankingConfigurationResponse create(RankingConfigurationRequest request) {
        String name = request.name().trim();
        List<ProfileCompletionCalculator.CriterionDefinition> definitions = normalize(request.criteria());
        BigDecimal strengthThreshold = thresholdOrDefault(
                request.strengthThreshold(), DEFAULT_STRENGTH_THRESHOLD);
        BigDecimal weaknessThreshold = thresholdOrDefault(
                request.weaknessThreshold(), DEFAULT_WEAKNESS_THRESHOLD);
        BigDecimal minimumCompliance = thresholdOrDefault(
                request.minimumCompliancePercentage(), DEFAULT_MINIMUM_COMPLIANCE);
        if (weaknessThreshold.compareTo(strengthThreshold) >= 0) {
            throw new InvalidRecruitmentRequestException(
                    "El umbral de debilidad debe ser menor que el umbral de fortaleza");
        }
        RankingConfiguration previous = configurationRepository
                .findFirstByNameIgnoreCaseOrderByVersionDesc(name).orElse(null);
        if (previous != null) {
            previous.setActive(false);
            configurationRepository.save(previous);
        }

        RankingConfiguration configuration = new RankingConfiguration();
        configuration.setName(name);
        configuration.setVersion(previous == null ? 1 : previous.getVersion() + 1);
        configuration.setDescription(trimToNull(request.description()));
        configuration.setCreatedBy(defaultIfBlank(request.createdBy(), "Sistema"));
        configuration.setStrengthThreshold(strengthThreshold);
        configuration.setWeaknessThreshold(weaknessThreshold);
        configuration.setMinimumCompliancePercentage(minimumCompliance);
        configuration.setActive(true);
        configuration.setSupersedes(previous);
        configurationRepository.saveAndFlush(configuration);

        definitions.forEach(definition -> {
            RankingConfigurationCriterion criterion = new RankingConfigurationCriterion();
            criterion.setConfiguration(configuration);
            criterion.setArea(definition.area());
            criterion.setLabel(definition.label());
            criterion.setWeight(definition.weight());
            criterionRepository.save(criterion);
        });
        criterionRepository.flush();
        return toResponse(configuration);
    }

    public RankingConfiguration requireConfiguration(Long id) {
        return configurationRepository.findById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe la configuración de ranking con identificador " + id));
    }

    public List<ProfileCompletionCalculator.CriterionDefinition> definitions(Long id) {
        requireConfiguration(id);
        return criterionRepository.findByConfigurationIdOrderByIdAsc(id).stream()
                .map(criterion -> new ProfileCompletionCalculator.CriterionDefinition(
                        criterion.getArea(), criterion.getLabel(), criterion.getWeight()))
                .toList();
    }

    public List<ProfileCompletionCalculator.CriterionDefinition> normalize(List<TrioCriterionRequest> requested) {
        Set<ProfileArea> areas = EnumSet.noneOf(ProfileArea.class);
        List<ProfileCompletionCalculator.CriterionDefinition> definitions = new ArrayList<>();
        for (TrioCriterionRequest criterion : requested) {
            if (!areas.add(criterion.area())) {
                throw new InvalidRecruitmentRequestException(
                        "El área " + criterion.area().label() + " está repetida");
            }
            definitions.add(new ProfileCompletionCalculator.CriterionDefinition(
                    criterion.area(), criterion.area().label(),
                    criterion.weight().setScale(2, RoundingMode.HALF_UP)));
        }
        if (!areas.equals(EnumSet.allOf(ProfileArea.class))) {
            throw new InvalidRecruitmentRequestException("Debes asignar un peso a todas las áreas del perfil");
        }
        if (definitions.stream()
                .filter(definition -> definition.area() == ProfileArea.EVALUATION_SCORE)
                .anyMatch(definition -> definition.weight().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new InvalidRecruitmentRequestException(
                    "El puntaje de evaluación debe tener una ponderación mayor a 0%");
        }
        BigDecimal total = definitions.stream()
                .map(ProfileCompletionCalculator.CriterionDefinition::weight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(REQUIRED_TOTAL) != 0) {
            throw new InvalidRecruitmentRequestException(
                    "La suma de los pesos debe ser exactamente 100%. Total recibido: " + total + "%");
        }
        return List.copyOf(definitions);
    }

    private RankingConfigurationResponse toResponse(RankingConfiguration configuration) {
        List<TrioCriterionResponse> criteria = criterionRepository
                .findByConfigurationIdOrderByIdAsc(configuration.getId()).stream()
                .map(criterion -> new TrioCriterionResponse(
                        criterion.getId(), criterion.getArea(), criterion.getLabel(), criterion.getWeight()))
                .toList();
        return new RankingConfigurationResponse(
                configuration.getId(), configuration.getName(), configuration.getVersion(),
                configuration.getDescription(), configuration.isActive(), configuration.getCreatedBy(),
                configuration.getCreatedAt(),
                configuration.getSupersedes() == null ? null : configuration.getSupersedes().getId(),
                configuration.getStrengthThreshold(), configuration.getWeaknessThreshold(),
                configuration.getMinimumCompliancePercentage(),
                criteria);
    }

    private BigDecimal thresholdOrDefault(BigDecimal value, BigDecimal fallback) {
        return (value == null ? fallback : value).setScale(2, RoundingMode.HALF_UP);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String defaultIfBlank(String value, String fallback) {
        String normalized = trimToNull(value);
        return normalized == null ? fallback : normalized;
    }
}
