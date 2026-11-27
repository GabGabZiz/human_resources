package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDocument;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidateDocumentRepository extends JpaRepository<CandidateDocument, Long> {
    List<CandidateDocument> findAllByCandidateIdOrderByUploadedAtDescIdDesc(Long candidateId);

    boolean existsByCandidateIdAndDocumentTypeAndContentHash(
            Long candidateId,
            CandidateDocumentType documentType,
            String contentHash
    );

    boolean existsByCandidateIdAndDocumentType(Long candidateId, CandidateDocumentType documentType);
}
