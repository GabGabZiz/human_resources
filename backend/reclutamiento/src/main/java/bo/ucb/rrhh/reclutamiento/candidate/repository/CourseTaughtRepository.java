package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CourseTaught;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseTaughtRepository extends JpaRepository<CourseTaught, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<CourseTaught> findByResumeIdOrderByTitleAsc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<CourseTaught> findDetailsById(Long id);
}
