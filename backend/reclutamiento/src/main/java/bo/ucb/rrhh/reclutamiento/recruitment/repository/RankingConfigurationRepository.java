package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.RankingConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface RankingConfigurationRepository extends JpaRepository<RankingConfiguration, Long> {
    List<RankingConfiguration> findAllByOrderByCreatedAtDescIdDesc();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RankingConfiguration> findFirstByNameIgnoreCaseOrderByVersionDesc(String name);
}
