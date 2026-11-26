package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.WorkReference;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkReferenceRepository extends JpaRepository<WorkReference, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<WorkReference> findByResumeIdOrderByFullNameAsc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<WorkReference> findDetailsById(Long id);
}
