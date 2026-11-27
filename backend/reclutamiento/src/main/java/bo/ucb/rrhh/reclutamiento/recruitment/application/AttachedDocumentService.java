package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AttachedDocumentRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AttachedDocumentResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.AttachedDocument;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.DocumentType;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AttachedDocumentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttachedDocumentService {

    private final AttachedDocumentRepository documentRepository;
    private final PostulationRepository postulationRepository;
    private final DocumentTypeService documentTypeService;

    @Transactional
    public AttachedDocumentResponse create(Long postulationId, AttachedDocumentRequest request) {
        Postulation postulation = postulationRepository.findDetailedById(postulationId)
                .orElseThrow(() -> postulationNotFound(postulationId));
        DocumentType documentType = documentTypeService.findType(request.documentTypeId());
        String contentHash = request.contentHash().trim();
        if (documentRepository.existsByContentHash(contentHash)) {
            throw duplicateHash(contentHash);
        }

        AttachedDocument document = new AttachedDocument();
        document.setPostulation(postulation);
        applyFields(document, documentType, request, contentHash);
        try {
            return toResponse(documentRepository.saveAndFlush(document));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateHash(contentHash);
        }
    }

    public List<AttachedDocumentResponse> findAllByPostulation(Long postulationId) {
        if (!postulationRepository.existsById(postulationId)) {
            throw postulationNotFound(postulationId);
        }
        return documentRepository.findByPostulationIdOrderByDocumentDateDescIdDesc(postulationId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AttachedDocumentResponse findById(Long id) {
        return toResponse(findDocument(id));
    }

    @Transactional
    public AttachedDocumentResponse update(Long id, AttachedDocumentRequest request) {
        AttachedDocument document = findDocument(id);
        DocumentType documentType = documentTypeService.findType(request.documentTypeId());
        String contentHash = request.contentHash().trim();
        if (documentRepository.existsByContentHashAndIdNot(contentHash, id)) {
            throw duplicateHash(contentHash);
        }
        applyFields(document, documentType, request, contentHash);
        try {
            return toResponse(documentRepository.saveAndFlush(document));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateHash(contentHash);
        }
    }

    @Transactional
    public void delete(Long id) {
        AttachedDocument document = findDocument(id);
        documentRepository.delete(document);
        documentRepository.flush();
    }

    private void applyFields(
            AttachedDocument document,
            DocumentType documentType,
            AttachedDocumentRequest request,
            String contentHash
    ) {
        document.setDocumentType(documentType);
        document.setName(request.name().trim());
        document.setUrl(request.url().trim());
        document.setContentHash(contentHash);
    }

    private AttachedDocument findDocument(Long id) {
        return documentRepository.findDetailedById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe el documento con identificador " + id
                ));
    }

    private AttachedDocumentResponse toResponse(AttachedDocument document) {
        return new AttachedDocumentResponse(
                document.getId(),
                document.getPostulation().getId(),
                document.getDocumentType().getId(),
                document.getDocumentType().getTitle(),
                document.getName(),
                document.getUrl(),
                document.getContentHash(),
                document.getDocumentDate()
        );
    }

    private RecruitmentNotFoundException postulationNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la postulación con identificador " + id);
    }

    private RecruitmentConflictException duplicateHash(String contentHash) {
        return new RecruitmentConflictException(
                "Ya existe un documento registrado con el hash " + contentHash
        );
    }
}
