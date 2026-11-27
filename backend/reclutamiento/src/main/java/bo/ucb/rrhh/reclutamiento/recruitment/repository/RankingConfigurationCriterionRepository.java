package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.RankingConfigurationCriterion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RankingConfigurationCriterionRepository
        extends JpaRepository<RankingConfigurationCriterion, Long> {
    @EntityGraph(attributePaths = "configuration")
    List<RankingConfigurationCriterion> findByConfigurationIdOrderByIdAsc(Long configurationId);
}
