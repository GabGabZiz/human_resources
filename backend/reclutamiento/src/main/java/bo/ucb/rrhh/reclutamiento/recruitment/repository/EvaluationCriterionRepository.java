package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationCriterion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluationCriterionRepository extends JpaRepository<EvaluationCriterion, String> {
    List<EvaluationCriterion> findAllByOrderByDisplayOrderAsc();
}
