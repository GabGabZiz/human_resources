package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Distinction;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DistinctionRepository extends JpaRepository<Distinction, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = {"resume", "distinctionClass", "distinctionType"})
    List<Distinction> findByResumeIdOrderByDistinctionDateDesc(Long resumeId);

    @EntityGraph(attributePaths = {"resume", "distinctionClass", "distinctionType"})
    Optional<Distinction> findDetailsById(Long id);

    boolean existsByDistinctionClassId(Long distinctionClassId);

    boolean existsByDistinctionTypeId(Long distinctionTypeId);
}
