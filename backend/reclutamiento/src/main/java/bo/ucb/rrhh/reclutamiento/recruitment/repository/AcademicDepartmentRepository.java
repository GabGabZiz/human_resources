package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicDepartment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcademicDepartmentRepository extends JpaRepository<AcademicDepartment, Long> {
    List<AcademicDepartment> findByActiveTrueOrderByNameAsc();
}
