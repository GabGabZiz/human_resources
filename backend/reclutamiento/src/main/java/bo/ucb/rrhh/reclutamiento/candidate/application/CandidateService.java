package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateResponse;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CreateCandidateRequest;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateDuplicateCaseRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final CandidateDuplicateCaseRepository duplicateCaseRepository;
    private final AuditMetadataProvider auditMetadataProvider;
    private final CandidateDuplicateService duplicateService;

    @Transactional
    public CandidateResponse create(CreateCandidateRequest request) {
        String documentType = normalizeDocumentType(request.documentType());
        String documentNumber = request.documentNumber().trim();

        if (candidateRepository.existsByDocumentTypeAndDocumentNumber(documentType, documentNumber)) {
            throw new DuplicateCandidateException(documentType, documentNumber);
        }

        Candidate candidate = new Candidate();
        applyFields(candidate, request, documentType, documentNumber);
        auditMetadataProvider.applyTo(candidate);

        try {
            Candidate saved = candidateRepository.saveAndFlush(candidate);
            duplicateService.detectFor(saved);
            return toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCandidateException(documentType, documentNumber);
        }
    }

    public CandidateResponse findById(Long id) {
        return candidateRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new CandidateNotFoundException(id));
    }

    public Page<CandidateResponse> findAll(Pageable pageable) {
        return candidateRepository.findAllByActiveTrue(pageable).map(this::toResponse);
    }

    public Page<CandidateResponse> search(String query, String documentType, Pageable pageable) {
        String normalizedQuery = trimToNull(query);
        String normalizedDocumentType = trimToNull(documentType);
        return candidateRepository.search(
                normalizedQuery == null ? "" : normalizedQuery,
                normalizedDocumentType == null ? "" : normalizeDocumentType(normalizedDocumentType),
                pageable
        ).map(this::toResponse);
    }

    @Transactional
    public CandidateResponse update(Long id, CreateCandidateRequest request) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));

        String documentType = normalizeDocumentType(request.documentType());
        String documentNumber = request.documentNumber().trim();

        if (candidateRepository.existsByDocumentTypeAndDocumentNumberAndIdNot(
                documentType,
                documentNumber,
                id
        )) {
            throw new DuplicateCandidateException(documentType, documentNumber);
        }

        applyFields(candidate, request, documentType, documentNumber);

        try {
            Candidate saved = candidateRepository.saveAndFlush(candidate);
            duplicateService.detectFor(saved);
            return toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCandidateException(documentType, documentNumber);
        }
    }

    @Transactional
    public void delete(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));

        try {
            duplicateCaseRepository.deleteAllByCandidateId(id);
            candidateRepository.delete(candidate);
            candidateRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new CandidateDeletionConflictException(id);
        }
    }

    private void applyFields(
            Candidate candidate,
            CreateCandidateRequest request,
            String documentType,
            String documentNumber
    ) {
        candidate.setFirstLastName(request.firstLastName().trim());
        candidate.setSecondLastName(trimToNull(request.secondLastName()));
        candidate.setNames(request.names().trim());
        candidate.setMarriedLastName(trimToNull(request.marriedLastName()));
        candidate.setDocumentType(documentType);
        candidate.setDocumentNumber(documentNumber);
        candidate.setDocumentIssuedIn(trimToNull(request.documentIssuedIn()));
        candidate.setGender(trimToNull(request.gender()));
        candidate.setMaritalStatus(trimToNull(request.maritalStatus()));
        candidate.setBirthdate(request.birthdate());
        candidate.setBirthPlace(trimToNull(request.birthPlace()));
        candidate.setNationality(trimToNull(request.nationality()));
        candidate.setAddress(trimToNull(request.address()));
        candidate.setZone(trimToNull(request.zone()));
        candidate.setPensionFund(trimToNull(request.pensionFund()));
        candidate.setHomeTelephone(trimToNull(request.homeTelephone()));
        candidate.setCellphone(trimToNull(request.cellphone()));
        candidate.setEmail(normalizeEmail(request.email()));
        if (request.availability() != null) {
            candidate.setAvailability(request.availability());
        }
        candidate.setAvailableFrom(request.availableFrom());
    }

    private CandidateResponse toResponse(Candidate candidate) {
        return new CandidateResponse(
                candidate.getId(),
                candidate.getFirstLastName(),
                candidate.getSecondLastName(),
                candidate.getNames(),
                candidate.getMarriedLastName(),
                candidate.getDocumentType(),
                candidate.getDocumentNumber(),
                candidate.getDocumentIssuedIn(),
                candidate.getGender(),
                candidate.getMaritalStatus(),
                candidate.getBirthdate(),
                candidate.getBirthPlace(),
                candidate.getNationality(),
                candidate.getAddress(),
                candidate.getZone(),
                candidate.getPensionFund(),
                candidate.getHomeTelephone(),
                candidate.getCellphone(),
                candidate.getEmail(),
                candidate.getAvailability(),
                candidate.getAvailableFrom(),
                candidate.getTxDate(),
                candidate.isActive(),
                candidate.getMergedInto() == null ? null : candidate.getMergedInto().getId()
        );
    }

    private String normalizeDocumentType(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeEmail(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
