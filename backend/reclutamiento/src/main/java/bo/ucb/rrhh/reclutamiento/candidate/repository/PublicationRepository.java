package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Publication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PublicationRepository extends JpaRepository<Publication, Long> {

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = {"resume", "type"})
    List<Publication> findByResumeIdOrderByPublicationDateDesc(Long resumeId);

    @EntityGraph(attributePaths = {"resume", "type"})
    Optional<Publication> findDetailsById(Long id);

    boolean existsByTypeId(Long typeId);
}
