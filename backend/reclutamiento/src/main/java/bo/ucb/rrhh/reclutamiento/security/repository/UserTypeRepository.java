package bo.ucb.rrhh.reclutamiento.security.repository;

import bo.ucb.rrhh.reclutamiento.security.domain.UserType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserTypeRepository extends JpaRepository<UserType, Long> {
    List<UserType> findAllByOrderByNameAsc();
    Optional<UserType> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
