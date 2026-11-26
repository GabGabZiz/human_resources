package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicGrade;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicGradeRepository extends JpaRepository<AcademicGrade, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<AcademicGrade> findByResumeIdOrderByGraduationDateDesc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<AcademicGrade> findDetailsById(Long id);
}
