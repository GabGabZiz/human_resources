package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AuditActivity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuditActivityRepository extends JpaRepository<AuditActivity, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = {"resume", "type"})
    List<AuditActivity> findByResumeIdOrderByActivityDateDesc(Long resumeId);

    @EntityGraph(attributePaths = {"resume", "type"})
    Optional<AuditActivity> findDetailsById(Long id);

    boolean existsByTypeId(Long typeId);
}
