package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.CandidateEvaluation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationStatus;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;

public interface CandidateEvaluationRepository extends JpaRepository<CandidateEvaluation, Long> {
    @EntityGraph(attributePaths = {"postulation", "postulation.callForApplication",
            "postulation.resume", "postulation.resume.candidate"})
    List<CandidateEvaluation> findAllByOrderByUpdatedAtDesc();

    Optional<CandidateEvaluation> findByPostulationIdAndStatus(Long postulationId, EvaluationStatus status);

    @Query("""
            select count(evaluation)
            from CandidateEvaluation evaluation
            where evaluation.postulation.callForApplication.id = :callId
              and evaluation.status = :status
              and evaluation.postulation.state in :states
            """)
    long countEligibleByCallAndStatus(
            @Param("callId") Long callId,
            @Param("status") EvaluationStatus status,
            @Param("states") Collection<PostulationState> states
    );
}
