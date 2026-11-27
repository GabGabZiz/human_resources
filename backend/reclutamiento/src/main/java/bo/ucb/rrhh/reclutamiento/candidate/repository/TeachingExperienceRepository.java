package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.TeachingExperience;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeachingExperienceRepository extends JpaRepository<TeachingExperience, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<TeachingExperience> findByResumeIdOrderByStartDateDesc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<TeachingExperience> findDetailsById(Long id);
}
