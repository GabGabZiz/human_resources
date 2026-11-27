package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.AttachedDocument;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttachedDocumentRepository extends JpaRepository<AttachedDocument, Long> {

    @EntityGraph(attributePaths = {"postulation", "documentType"})
    List<AttachedDocument> findByPostulationIdOrderByDocumentDateDescIdDesc(Long postulationId);

    @EntityGraph(attributePaths = {"postulation", "documentType"})
    Optional<AttachedDocument> findDetailedById(Long id);

    boolean existsByContentHash(String contentHash);

    boolean existsByContentHashAndIdNot(String contentHash, Long id);

    boolean existsByDocumentTypeId(Long documentTypeId);

    boolean existsByPostulationId(Long postulationId);

    long countByPostulationCallForApplicationId(Long callId);
}
