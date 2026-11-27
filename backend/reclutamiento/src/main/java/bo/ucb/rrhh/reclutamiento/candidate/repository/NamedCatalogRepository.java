package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.NamedCatalog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.Optional;

@NoRepositoryBean
public interface NamedCatalogRepository<T extends NamedCatalog> extends JpaRepository<T, Long> {

    Optional<T> findByTitleIgnoreCase(String title);

    List<T> findAllByOrderByTitleAsc();
}
