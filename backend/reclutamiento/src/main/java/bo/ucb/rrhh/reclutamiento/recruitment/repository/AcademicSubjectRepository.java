package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicSubject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcademicSubjectRepository extends JpaRepository<AcademicSubject, Long> {
    List<AcademicSubject> findByDepartmentIdAndActiveTrueOrderByNameAsc(Long departmentId);

    boolean existsByDepartmentIdAndCodeIgnoreCase(Long departmentId, String code);

    boolean existsByDepartmentIdAndNameIgnoreCase(Long departmentId, String name);

    boolean existsByDepartmentIdAndCodeIgnoreCaseAndIdNot(Long departmentId, String code, Long id);

    boolean existsByDepartmentIdAndNameIgnoreCaseAndIdNot(Long departmentId, String name, Long id);
}
