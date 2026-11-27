package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.RelativeDeclaration;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RelativeDeclarationRepository extends JpaRepository<RelativeDeclaration, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    List<RelativeDeclaration> findByResumeIdOrderByFullNameAsc(Long resumeId);

    @EntityGraph(attributePaths = "resume")
    Optional<RelativeDeclaration> findDetailsById(Long id);
}
