package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentTypeRepository extends JpaRepository<DocumentType, Long> {
    List<DocumentType> findAllByOrderByTitleAsc();

    boolean existsByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCaseAndIdNot(String title, Long id);
}
