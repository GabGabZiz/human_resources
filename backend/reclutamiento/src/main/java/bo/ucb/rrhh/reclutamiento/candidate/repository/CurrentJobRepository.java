package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CurrentJob;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CurrentJobRepository extends JpaRepository<CurrentJob, Long> {

    @EntityGraph(attributePaths = "resume")
    Optional<CurrentJob> findByResumeId(Long resumeId);

    boolean existsByResumeId(Long resumeId);
}
