package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.WorkReferenceRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.WorkReferenceResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.domain.WorkReference;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.WorkReferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkReferenceService {

    private final WorkReferenceRepository workReferenceRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public WorkReferenceResponse create(Long resumeId, WorkReferenceRequest request) {
        Resume resume = requireResume(resumeId);
        WorkReference reference = new WorkReference();
        reference.setResume(resume);
        applyFields(reference, request);
        return toResponse(workReferenceRepository.saveAndFlush(reference));
    }

    public WorkReferenceResponse findById(Long id) {
        return workReferenceRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new WorkReferenceNotFoundException(id));
    }

    public List<WorkReferenceResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return workReferenceRepository.findByResumeIdOrderByFullNameAsc(resumeId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public WorkReferenceResponse update(Long id, WorkReferenceRequest request) {
        WorkReference reference = workReferenceRepository.findDetailsById(id)
                .orElseThrow(() -> new WorkReferenceNotFoundException(id));
        applyFields(reference, request);
        return toResponse(workReferenceRepository.saveAndFlush(reference));
    }

    @Transactional
    public void delete(Long id) {
        WorkReference reference = workReferenceRepository.findDetailsById(id)
                .orElseThrow(() -> new WorkReferenceNotFoundException(id));
        workReferenceRepository.delete(reference);
        workReferenceRepository.flush();
    }

    private Resume requireResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void applyFields(WorkReference reference, WorkReferenceRequest request) {
        reference.setFullName(request.fullName().trim());
        reference.setPositionTitle(trimToNull(request.positionTitle()));
        reference.setInstitution(trimToNull(request.institution()));
        reference.setEmploymentRelationship(trimToNull(request.employmentRelationship()));
        reference.setPhone(trimToNull(request.phone()));
        String email = trimToNull(request.email());
        reference.setEmail(email == null ? null : email.toLowerCase(Locale.ROOT));
    }

    private WorkReferenceResponse toResponse(WorkReference reference) {
        return new WorkReferenceResponse(
                reference.getId(),
                reference.getResume().getId(),
                reference.getFullName(),
                reference.getPositionTitle(),
                reference.getInstitution(),
                reference.getEmploymentRelationship(),
                reference.getPhone(),
                reference.getEmail()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
