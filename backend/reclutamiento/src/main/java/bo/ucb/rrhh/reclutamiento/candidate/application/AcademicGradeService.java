package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AcademicGradeRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AcademicGradeResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicGrade;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AcademicGradeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AcademicGradeService {

    private final AcademicGradeRepository academicGradeRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public AcademicGradeResponse create(Long resumeId, AcademicGradeRequest request) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
        AcademicGrade academicGrade = new AcademicGrade();
        academicGrade.setResume(resume);
        applyFields(academicGrade, request);
        return toResponse(academicGradeRepository.saveAndFlush(academicGrade));
    }

    public AcademicGradeResponse findById(Long id) {
        return academicGradeRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new AcademicGradeNotFoundException(id));
    }

    public List<AcademicGradeResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return academicGradeRepository.findByResumeIdOrderByGraduationDateDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AcademicGradeResponse update(Long id, AcademicGradeRequest request) {
        AcademicGrade academicGrade = academicGradeRepository.findDetailsById(id)
                .orElseThrow(() -> new AcademicGradeNotFoundException(id));
        applyFields(academicGrade, request);
        return toResponse(academicGradeRepository.saveAndFlush(academicGrade));
    }

    @Transactional
    public void delete(Long id) {
        AcademicGrade academicGrade = academicGradeRepository.findDetailsById(id)
                .orElseThrow(() -> new AcademicGradeNotFoundException(id));
        academicGradeRepository.delete(academicGrade);
        academicGradeRepository.flush();
    }

    private void requireResume(Long resumeId) {
        if (!resumeRepository.existsById(resumeId)) {
            throw new ResumeNotFoundException(resumeId);
        }
    }

    private void applyFields(AcademicGrade academicGrade, AcademicGradeRequest request) {
        academicGrade.setTitle(request.title().trim());
        academicGrade.setInstitution(request.institution().trim());
        academicGrade.setGrade(request.grade().trim());
        academicGrade.setGraduationDate(request.graduationDate());
    }

    private AcademicGradeResponse toResponse(AcademicGrade academicGrade) {
        return new AcademicGradeResponse(
                academicGrade.getId(),
                academicGrade.getResume().getId(),
                academicGrade.getTitle(),
                academicGrade.getInstitution(),
                academicGrade.getGrade(),
                academicGrade.getGraduationDate()
        );
    }
}
