package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AcademicDepartmentResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AcademicSubjectResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AcademicSubjectRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicDepartment;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicSubject;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AcademicDepartmentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AcademicSubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CallCatalogService {
    private final AcademicDepartmentRepository departmentRepository;
    private final AcademicSubjectRepository subjectRepository;
    private final CallForApplicationRepository callRepository;

    public List<AcademicDepartmentResponse> findDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(item -> new AcademicDepartmentResponse(item.getId(), item.getCode(), item.getName()))
                .toList();
    }

    public List<AcademicSubjectResponse> findSubjects(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new RecruitmentNotFoundException(
                    "No existe el departamento o carrera con identificador " + departmentId
            );
        }
        return subjectRepository.findByDepartmentIdAndActiveTrueOrderByNameAsc(departmentId).stream()
                .map(item -> new AcademicSubjectResponse(
                        item.getId(), item.getDepartment().getId(), item.getCode(), item.getName()
                ))
                .toList();
    }

    @Transactional
    public AcademicSubjectResponse createSubject(AcademicSubjectRequest request) {
        AcademicDepartment department = findActiveDepartment(request.departmentId());
        String code = normalizeCode(request.code());
        String name = request.name().trim();
        validateUniqueSubject(department.getId(), code, name, null);

        AcademicSubject subject = new AcademicSubject();
        subject.setDepartment(department);
        subject.setCode(code);
        subject.setName(name);
        subject.setActive(true);
        return toResponse(subjectRepository.saveAndFlush(subject));
    }

    @Transactional
    public AcademicSubjectResponse updateSubject(Long id, AcademicSubjectRequest request) {
        AcademicSubject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe la asignatura con identificador " + id
                ));
        AcademicDepartment department = findActiveDepartment(request.departmentId());
        if (callRepository.existsByAcademicSubjectId(id)
                && !subject.getDepartment().getId().equals(department.getId())) {
            throw new RecruitmentConflictException(
                    "No se puede cambiar de carrera una asignatura vinculada a convocatorias"
            );
        }
        String code = normalizeCode(request.code());
        String name = request.name().trim();
        validateUniqueSubject(department.getId(), code, name, id);

        subject.setDepartment(department);
        subject.setCode(code);
        subject.setName(name);
        AcademicSubject saved = subjectRepository.saveAndFlush(subject);
        callRepository.synchronizeSubjectSnapshot(saved.getId(), saved.getCode(), saved.getName());
        return toResponse(saved);
    }

    @Transactional
    public void deleteSubject(Long id) {
        AcademicSubject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe la asignatura con identificador " + id
                ));
        if (callRepository.existsByAcademicSubjectId(id)) {
            throw new RecruitmentConflictException(
                    "No se puede eliminar la asignatura porque está vinculada a una convocatoria"
            );
        }
        subjectRepository.delete(subject);
        subjectRepository.flush();
    }

    private AcademicDepartment findActiveDepartment(Long id) {
        AcademicDepartment department = departmentRepository.findById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe el departamento o carrera seleccionado"
                ));
        if (!department.isActive()) {
            throw new InvalidRecruitmentRequestException(
                    "El departamento o carrera seleccionado no está disponible"
            );
        }
        return department;
    }

    private void validateUniqueSubject(Long departmentId, String code, String name, Long currentId) {
        boolean repeatedCode = currentId == null
                ? subjectRepository.existsByDepartmentIdAndCodeIgnoreCase(departmentId, code)
                : subjectRepository.existsByDepartmentIdAndCodeIgnoreCaseAndIdNot(departmentId, code, currentId);
        boolean repeatedName = currentId == null
                ? subjectRepository.existsByDepartmentIdAndNameIgnoreCase(departmentId, name)
                : subjectRepository.existsByDepartmentIdAndNameIgnoreCaseAndIdNot(departmentId, name, currentId);
        if (repeatedCode) {
            throw new RecruitmentConflictException(
                    "Ya existe una asignatura con el código " + code + " en esta carrera"
            );
        }
        if (repeatedName) {
            throw new RecruitmentConflictException(
                    "Ya existe una asignatura con el nombre " + name + " en esta carrera"
            );
        }
    }

    private String normalizeCode(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private AcademicSubjectResponse toResponse(AcademicSubject item) {
        return new AcademicSubjectResponse(
                item.getId(), item.getDepartment().getId(), item.getCode(), item.getName()
        );
    }
}
