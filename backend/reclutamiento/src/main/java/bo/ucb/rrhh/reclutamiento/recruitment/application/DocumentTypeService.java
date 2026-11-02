package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DocumentTypeRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DocumentTypeResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.DocumentType;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AttachedDocumentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.DocumentTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentTypeService {

    private final DocumentTypeRepository documentTypeRepository;
    private final AttachedDocumentRepository documentRepository;

    @Transactional
    public DocumentTypeResponse create(DocumentTypeRequest request) {
        String title = request.title().trim();
        if (documentTypeRepository.existsByTitleIgnoreCase(title)) {
            throw duplicate(title);
        }

        DocumentType type = new DocumentType();
        type.setTitle(title);
        try {
            return toResponse(documentTypeRepository.saveAndFlush(type));
        } catch (DataIntegrityViolationException exception) {
            throw duplicate(title);
        }
    }

    public List<DocumentTypeResponse> findAll() {
        return documentTypeRepository.findAllByOrderByTitleAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DocumentTypeResponse findById(Long id) {
        return toResponse(findType(id));
    }

    @Transactional
    public DocumentTypeResponse update(Long id, DocumentTypeRequest request) {
        DocumentType type = findType(id);
        String title = request.title().trim();
        if (documentTypeRepository.existsByTitleIgnoreCaseAndIdNot(title, id)) {
            throw duplicate(title);
        }
        type.setTitle(title);
        try {
            return toResponse(documentTypeRepository.saveAndFlush(type));
        } catch (DataIntegrityViolationException exception) {
            throw duplicate(title);
        }
    }

    @Transactional
    public void delete(Long id) {
        DocumentType type = findType(id);
        if (documentRepository.existsByDocumentTypeId(id)) {
            throw new RecruitmentConflictException(
                    "El tipo documental " + id + " está siendo utilizado por al menos un documento"
            );
        }
        documentTypeRepository.delete(type);
        documentTypeRepository.flush();
    }

    DocumentType findType(Long id) {
        return documentTypeRepository.findById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe el tipo documental con identificador " + id
                ));
    }

    private DocumentTypeResponse toResponse(DocumentType type) {
        return new DocumentTypeResponse(type.getId(), type.getTitle());
    }

    private RecruitmentConflictException duplicate(String title) {
        return new RecruitmentConflictException("Ya existe un tipo documental llamado " + title);
    }
}
