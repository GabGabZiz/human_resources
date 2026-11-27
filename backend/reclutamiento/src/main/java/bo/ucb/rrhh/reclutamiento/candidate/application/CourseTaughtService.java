package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CourseTaughtRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CourseTaughtResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CourseTaught;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CourseTaughtRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseTaughtService {

    private final CourseTaughtRepository courseTaughtRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public CourseTaughtResponse create(Long resumeId, CourseTaughtRequest request) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
        CourseTaught course = new CourseTaught();
        course.setResume(resume);
        applyFields(course, request);
        return toResponse(courseTaughtRepository.saveAndFlush(course));
    }

    public CourseTaughtResponse findById(Long id) {
        return courseTaughtRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new CourseTaughtNotFoundException(id));
    }

    public List<CourseTaughtResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return courseTaughtRepository.findByResumeIdOrderByTitleAsc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CourseTaughtResponse update(Long id, CourseTaughtRequest request) {
        CourseTaught course = courseTaughtRepository.findDetailsById(id)
                .orElseThrow(() -> new CourseTaughtNotFoundException(id));
        applyFields(course, request);
        return toResponse(courseTaughtRepository.saveAndFlush(course));
    }

    @Transactional
    public void delete(Long id) {
        CourseTaught course = courseTaughtRepository.findDetailsById(id)
                .orElseThrow(() -> new CourseTaughtNotFoundException(id));
        courseTaughtRepository.delete(course);
        courseTaughtRepository.flush();
    }

    private void requireResume(Long resumeId) {
        if (!resumeRepository.existsById(resumeId)) {
            throw new ResumeNotFoundException(resumeId);
        }
    }

    private void applyFields(CourseTaught course, CourseTaughtRequest request) {
        course.setTitle(request.title().trim());
        course.setInstitution(request.institution().trim());
        course.setCity(trimToNull(request.city()));
        course.setCountry(trimToNull(request.country()));
    }

    private CourseTaughtResponse toResponse(CourseTaught course) {
        return new CourseTaughtResponse(
                course.getId(),
                course.getResume().getId(),
                course.getTitle(),
                course.getInstitution(),
                course.getCity(),
                course.getCountry()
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
