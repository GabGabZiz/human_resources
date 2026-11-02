package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AuditActivityRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AuditActivityResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AuditActivity;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AuditType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AuditActivityRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AuditTypeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditActivityService {

    private final AuditActivityRepository auditActivityRepository;
    private final AuditTypeRepository auditTypeRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public AuditActivityResponse create(Long resumeId, AuditActivityRequest request) {
        Resume resume = requireResume(resumeId);
        AuditActivity activity = new AuditActivity();
        activity.setResume(resume);
        applyFields(activity, request);
        return toResponse(auditActivityRepository.saveAndFlush(activity));
    }

    public AuditActivityResponse findById(Long id) {
        return auditActivityRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new AuditActivityNotFoundException(id));
    }

    public List<AuditActivityResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return auditActivityRepository.findByResumeIdOrderByActivityDateDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AuditActivityResponse update(Long id, AuditActivityRequest request) {
        AuditActivity activity = auditActivityRepository.findDetailsById(id)
                .orElseThrow(() -> new AuditActivityNotFoundException(id));
        applyFields(activity, request);
        return toResponse(auditActivityRepository.saveAndFlush(activity));
    }

    @Transactional
    public void delete(Long id) {
        AuditActivity activity = auditActivityRepository.findDetailsById(id)
                .orElseThrow(() -> new AuditActivityNotFoundException(id));
        auditActivityRepository.delete(activity);
        auditActivityRepository.flush();
    }

    private Resume requireResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void applyFields(AuditActivity activity, AuditActivityRequest request) {
        AuditType type = auditTypeRepository.findById(request.auditTypeId())
                .orElseThrow(() -> new CatalogNotFoundException(
                        CatalogKind.AUDIT_TYPE.displayName(), request.auditTypeId()
                ));
        activity.setType(type);
        activity.setTitle(request.title().trim());
        activity.setContractingOrganization(request.contractingOrganization().trim());
        activity.setActivityDate(request.activityDate());
    }

    private AuditActivityResponse toResponse(AuditActivity activity) {
        return new AuditActivityResponse(
                activity.getId(),
                activity.getResume().getId(),
                activity.getType().getId(),
                activity.getType().getTitle(),
                activity.getTitle(),
                activity.getContractingOrganization(),
                activity.getActivityDate()
        );
    }
}
