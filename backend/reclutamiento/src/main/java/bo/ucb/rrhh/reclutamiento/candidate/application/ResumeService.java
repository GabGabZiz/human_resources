package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final CandidateRepository candidateRepository;
    private final AuditMetadataProvider auditMetadataProvider;

    @Transactional
    public ResumeResponse create(Long candidateId, ResumeRequest request) {
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));

        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setVersion(resumeRepository.findMaxVersionByCandidateId(candidateId) + 1);
        applyFields(resume, request);
        auditMetadataProvider.applyTo(resume);

        return toResponse(resumeRepository.saveAndFlush(resume));
    }

    public ResumeResponse findById(Long id) {
        return resumeRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResumeNotFoundException(id));
    }

    public List<ResumeResponse> findAllByCandidate(Long candidateId) {
        if (!candidateRepository.existsById(candidateId)) {
            throw new CandidateNotFoundException(candidateId);
        }

        return resumeRepository.findByCandidateIdOrderByVersionDesc(candidateId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ResumeResponse update(Long id, ResumeRequest request) {
        Resume resume = resumeRepository.findDetailsById(id)
                .orElseThrow(() -> new ResumeNotFoundException(id));
        applyFields(resume, request);
        return toResponse(resumeRepository.saveAndFlush(resume));
    }

    @Transactional
    public void delete(Long id) {
        Resume resume = resumeRepository.findDetailsById(id)
                .orElseThrow(() -> new ResumeNotFoundException(id));

        try {
            resumeRepository.delete(resume);
            resumeRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResumeDeletionConflictException(id);
        }
    }

    private void applyFields(Resume resume, ResumeRequest request) {
        resume.setDate(request.date());
        resume.setPlace(trimToNull(request.place()));
        resume.setComment(trimToNull(request.comment()));
    }

    private ResumeResponse toResponse(Resume resume) {
        Candidate candidate = resume.getCandidate();
        return new ResumeResponse(
                resume.getId(),
                candidate.getId(),
                fullName(candidate),
                resume.getVersion(),
                resume.getDate(),
                resume.getPlace(),
                resume.getComment(),
                resume.getTxDate()
        );
    }

    private String fullName(Candidate candidate) {
        return Stream.of(
                        candidate.getNames(),
                        candidate.getFirstLastName(),
                        candidate.getSecondLastName()
                )
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .reduce((left, right) -> left + " " + right)
                .orElse("");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
