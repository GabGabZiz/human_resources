package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ProfessionalExperienceRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ProfessionalExperienceResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.ProfessionalExperience;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ProfessionalExperienceRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfessionalExperienceService {

    private final ProfessionalExperienceRepository professionalExperienceRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public ProfessionalExperienceResponse create(
            Long resumeId,
            ProfessionalExperienceRequest request
    ) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
        validateDateRange(request);

        ProfessionalExperience experience = new ProfessionalExperience();
        experience.setResume(resume);
        applyFields(experience, request);
        return toResponse(professionalExperienceRepository.saveAndFlush(experience));
    }

    public ProfessionalExperienceResponse findById(Long id) {
        return professionalExperienceRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ProfessionalExperienceNotFoundException(id));
    }

    public List<ProfessionalExperienceResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return professionalExperienceRepository.findByResumeIdOrderByStartDateDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProfessionalExperienceResponse update(
            Long id,
            ProfessionalExperienceRequest request
    ) {
        ProfessionalExperience experience = professionalExperienceRepository.findDetailsById(id)
                .orElseThrow(() -> new ProfessionalExperienceNotFoundException(id));
        validateDateRange(request);
        applyFields(experience, request);
        return toResponse(professionalExperienceRepository.saveAndFlush(experience));
    }

    @Transactional
    public void delete(Long id) {
        ProfessionalExperience experience = professionalExperienceRepository.findDetailsById(id)
                .orElseThrow(() -> new ProfessionalExperienceNotFoundException(id));
        professionalExperienceRepository.delete(experience);
        professionalExperienceRepository.flush();
    }

    private void validateDateRange(ProfessionalExperienceRequest request) {
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new InvalidExperienceDateRangeException();
        }
    }

    private void requireResume(Long resumeId) {
        if (!resumeRepository.existsById(resumeId)) {
            throw new ResumeNotFoundException(resumeId);
        }
    }

    private void applyFields(
            ProfessionalExperience experience,
            ProfessionalExperienceRequest request
    ) {
        experience.setProfessionalStartDate(request.professionalStartDate());
        experience.setWorkPlace(request.workPlace().trim());
        experience.setPositionTitle(request.positionTitle().trim());
        experience.setStartDate(request.startDate());
        experience.setEndDate(request.endDate());
    }

    private ProfessionalExperienceResponse toResponse(ProfessionalExperience experience) {
        return new ProfessionalExperienceResponse(
                experience.getId(),
                experience.getResume().getId(),
                experience.getProfessionalStartDate(),
                experience.getWorkPlace(),
                experience.getPositionTitle(),
                experience.getStartDate(),
                experience.getEndDate()
        );
    }
}
