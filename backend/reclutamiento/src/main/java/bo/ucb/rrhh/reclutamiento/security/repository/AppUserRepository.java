package bo.ucb.rrhh.reclutamiento.security.repository;

import bo.ucb.rrhh.reclutamiento.security.domain.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    @EntityGraph(attributePaths = "userType")
    Optional<AppUser> findByUsernameIgnoreCase(String username);

    @EntityGraph(attributePaths = "userType")
    Optional<AppUser> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "userType")
    Optional<AppUser> findDetailedById(Long id);

    @EntityGraph(attributePaths = "userType")
    List<AppUser> findAllByOrderByUsernameAsc();

    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByUserTypeId(Long userTypeId);
    long countByUserTypeNameIgnoreCaseAndStatusTrue(String userTypeName);
}
