package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.ProfessionalExperience;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfessionalExperienceRepository extends JpaRepository<ProfessionalExperience, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<ProfessionalExperience> findByResumeIdOrderByStartDateDesc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<ProfessionalExperience> findDetailsById(Long id);
}
