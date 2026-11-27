package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateDocumentResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDocument;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDocumentType;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateDocumentRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandidateDocumentService {
    private final CandidateRepository candidateRepository;
    private final CandidateDocumentRepository documentRepository;
    private final CandidateDocumentFileStorage fileStorage;

    @Transactional
    public List<CandidateDocumentResponse> createBatch(
            Long candidateId,
            List<MultipartFile> files,
            List<String> types
    ) {
        if (files == null || files.isEmpty() || files.size() != types.size()) {
            throw new InvalidCandidateDocumentException("Selecciona un archivo para cada respaldo marcado");
        }
        if (files.size() > 24) {
            throw new InvalidCandidateDocumentException("Solo puedes cargar hasta 24 documentos a la vez");
        }
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        List<StoredCandidateDocument> storedFiles = new ArrayList<>();
        try {
            List<CandidateDocument> documents = new ArrayList<>();
            for (int index = 0; index < files.size(); index++) {
                CandidateDocumentType type = parseType(types.get(index));
                StoredCandidateDocument stored = fileStorage.store(files.get(index));
                storedFiles.add(stored);
                if (documentRepository.existsByCandidateIdAndDocumentTypeAndContentHash(
                        candidateId, type, stored.contentHash()
                )) {
                    throw new InvalidCandidateDocumentException(
                            "El archivo " + stored.fileName() + " ya está registrado en este tipo de respaldo"
                    );
                }
                CandidateDocument document = new CandidateDocument();
                document.setCandidate(candidate);
                document.setDocumentType(type);
                document.setFileName(stored.fileName());
                document.setStorageKey(stored.storageKey());
                document.setContentType(stored.contentType());
                document.setFileSize(stored.fileSize());
                document.setContentHash(stored.contentHash());
                documents.add(document);
            }
            return documentRepository.saveAllAndFlush(documents).stream().map(this::toResponse).toList();
        } catch (DataIntegrityViolationException exception) {
            storedFiles.forEach(file -> fileStorage.deleteQuietly(file.storageKey()));
            throw new InvalidCandidateDocumentException("Uno o más documentos ya estaban registrados");
        } catch (RuntimeException exception) {
            storedFiles.forEach(file -> fileStorage.deleteQuietly(file.storageKey()));
            throw exception;
        }
    }

    public List<CandidateDocumentResponse> findAllByCandidate(Long candidateId) {
        if (!candidateRepository.existsById(candidateId)) throw new CandidateNotFoundException(candidateId);
        return documentRepository.findAllByCandidateIdOrderByUploadedAtDescIdDesc(candidateId)
                .stream().map(this::toResponse).toList();
    }

    public CandidateDocumentDownload download(Long id) {
        CandidateDocument document = findDocument(id);
        return new CandidateDocumentDownload(
                fileStorage.load(document.getStorageKey()),
                document.getFileName(),
                document.getContentType(),
                document.getFileSize()
        );
    }

    @Transactional
    public void delete(Long id) {
        CandidateDocument document = findDocument(id);
        String storageKey = document.getStorageKey();
        documentRepository.delete(document);
        documentRepository.flush();
        fileStorage.delete(storageKey);
    }

    private CandidateDocument findDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new CandidateDocumentNotFoundException(id));
    }

    private CandidateDocumentType parseType(String value) {
        try {
            return CandidateDocumentType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            throw new InvalidCandidateDocumentException("El tipo de documento seleccionado no es válido");
        }
    }

    private CandidateDocumentResponse toResponse(CandidateDocument document) {
        return new CandidateDocumentResponse(
                document.getId(),
                document.getCandidate().getId(),
                document.getDocumentType().name().toLowerCase(Locale.ROOT),
                document.getFileName(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedAt()
        );
    }
}
