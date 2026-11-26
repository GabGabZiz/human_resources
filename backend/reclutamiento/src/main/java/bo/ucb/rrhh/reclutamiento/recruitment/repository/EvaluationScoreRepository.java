package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EvaluationScoreRepository extends JpaRepository<EvaluationScore, Long> {
    List<EvaluationScore> findByEvaluationPostulationId(Long postulationId);

    @Modifying(flushAutomatically = true)
    @Query("delete from EvaluationScore score where score.evaluation.postulationId = :postulationId")
    int deleteAllByPostulationId(@Param("postulationId") Long postulationId);
}
