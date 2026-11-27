package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.TeachingExperienceRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.TeachingExperienceResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.domain.TeachingExperience;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.TeachingExperienceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeachingExperienceService {

    private final TeachingExperienceRepository teachingExperienceRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public TeachingExperienceResponse create(Long resumeId, TeachingExperienceRequest request) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
        validateDateRange(request);

        TeachingExperience experience = new TeachingExperience();
        experience.setResume(resume);
        applyFields(experience, request);
        return toResponse(teachingExperienceRepository.saveAndFlush(experience));
    }

    public TeachingExperienceResponse findById(Long id) {
        return teachingExperienceRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new TeachingExperienceNotFoundException(id));
    }

    public List<TeachingExperienceResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return teachingExperienceRepository.findByResumeIdOrderByStartDateDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TeachingExperienceResponse update(Long id, TeachingExperienceRequest request) {
        TeachingExperience experience = teachingExperienceRepository.findDetailsById(id)
                .orElseThrow(() -> new TeachingExperienceNotFoundException(id));
        validateDateRange(request);
        applyFields(experience, request);
        return toResponse(teachingExperienceRepository.saveAndFlush(experience));
    }

    @Transactional
    public void delete(Long id) {
        TeachingExperience experience = teachingExperienceRepository.findDetailsById(id)
                .orElseThrow(() -> new TeachingExperienceNotFoundException(id));
        teachingExperienceRepository.delete(experience);
        teachingExperienceRepository.flush();
    }

    private void validateDateRange(TeachingExperienceRequest request) {
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new InvalidExperienceDateRangeException();
        }
    }

    private void requireResume(Long resumeId) {
        if (!resumeRepository.existsById(resumeId)) {
            throw new ResumeNotFoundException(resumeId);
        }
    }

    private void applyFields(TeachingExperience experience, TeachingExperienceRequest request) {
        experience.setTeachingStartDate(request.teachingStartDate());
        experience.setUcbTeachingStartDate(request.ucbTeachingStartDate());
        experience.setSubject(request.subject().trim());
        experience.setUniversity(request.university().trim());
        experience.setStartDate(request.startDate());
        experience.setEndDate(request.endDate());
    }

    private TeachingExperienceResponse toResponse(TeachingExperience experience) {
        return new TeachingExperienceResponse(
                experience.getId(),
                experience.getResume().getId(),
                experience.getTeachingStartDate(),
                experience.getUcbTeachingStartDate(),
                experience.getSubject(),
                experience.getUniversity(),
                experience.getStartDate(),
                experience.getEndDate()
        );
    }
}
