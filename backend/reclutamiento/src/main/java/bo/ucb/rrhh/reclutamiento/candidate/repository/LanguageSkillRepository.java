package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.LanguageSkill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LanguageSkillRepository extends JpaRepository<LanguageSkill, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<LanguageSkill> findByResumeIdOrderByLanguageNameAsc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<LanguageSkill> findDetailsById(Long id);
}
