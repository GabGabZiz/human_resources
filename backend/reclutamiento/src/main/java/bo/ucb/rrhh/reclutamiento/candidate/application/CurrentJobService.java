package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CurrentJobRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CurrentJobResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CurrentJob;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CurrentJobRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CurrentJobService {

    private final CurrentJobRepository currentJobRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public CurrentJobResponse create(Long resumeId, CurrentJobRequest request) {
        Resume resume = resumeRepository.findByIdForUpdate(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));

        if (currentJobRepository.existsByResumeId(resumeId)) {
            throw new CurrentJobAlreadyExistsException(resumeId);
        }

        CurrentJob currentJob = new CurrentJob();
        currentJob.setResume(resume);
        applyFields(currentJob, request);

        try {
            return toResponse(currentJobRepository.saveAndFlush(currentJob));
        } catch (DataIntegrityViolationException exception) {
            throw new CurrentJobAlreadyExistsException(resumeId);
        }
    }

    public CurrentJobResponse findByResume(Long resumeId) {
        return findCurrentJob(resumeId);
    }

    @Transactional
    public CurrentJobResponse update(Long resumeId, CurrentJobRequest request) {
        CurrentJob currentJob = findCurrentJobEntity(resumeId);
        applyFields(currentJob, request);
        return toResponse(currentJobRepository.saveAndFlush(currentJob));
    }

    @Transactional
    public void delete(Long resumeId) {
        CurrentJob currentJob = findCurrentJobEntity(resumeId);
        currentJobRepository.delete(currentJob);
        currentJobRepository.flush();
    }

    private CurrentJobResponse findCurrentJob(Long resumeId) {
        return toResponse(findCurrentJobEntity(resumeId));
    }

    private CurrentJob findCurrentJobEntity(Long resumeId) {
        return currentJobRepository.findByResumeId(resumeId)
                .orElseThrow(() -> {
                    if (!resumeRepository.existsById(resumeId)) {
                        return new ResumeNotFoundException(resumeId);
                    }
                    return new CurrentJobNotFoundException(resumeId);
                });
    }

    private void applyFields(CurrentJob currentJob, CurrentJobRequest request) {
        currentJob.setEmployerName(request.employerName().trim());
        currentJob.setPositionTitle(request.positionTitle().trim());
        currentJob.setOfficeTelephone(trimToNull(request.officeTelephone()));
        currentJob.setOfficeAddress(trimToNull(request.officeAddress()));
        currentJob.setIncorporationDate(request.incorporationDate());
    }

    private CurrentJobResponse toResponse(CurrentJob currentJob) {
        return new CurrentJobResponse(
                currentJob.getId(),
                currentJob.getResume().getId(),
                currentJob.getEmployerName(),
                currentJob.getPositionTitle(),
                currentJob.getOfficeTelephone(),
                currentJob.getOfficeAddress(),
                currentJob.getIncorporationDate()
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
