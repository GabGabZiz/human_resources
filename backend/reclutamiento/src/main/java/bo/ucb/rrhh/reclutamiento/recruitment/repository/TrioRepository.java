package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.Trio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TrioRepository extends JpaRepository<Trio, Long> {

    @EntityGraph(attributePaths = "callForApplication")
    List<Trio> findAllByOrderByGenerationDateDescIdDesc();

    @EntityGraph(attributePaths = "callForApplication")
    List<Trio> findByCallForApplicationIdOrderByGenerationDateDescIdDesc(Long callId);

    @EntityGraph(attributePaths = "callForApplication")
    Optional<Trio> findDetailedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "callForApplication")
    @Query("select trio from Trio trio where trio.id = :id")
    Optional<Trio> findDetailedByIdForUpdate(@Param("id") Long id);

    long countByCallForApplicationId(Long callId);

    @Query("""
            select count(trio) from Trio trio
            where (select count(item) from TrioItem item where item.trio = trio) = 3
            """)
    long countCompleteTrios();

    @Query("""
            select count(trio) from Trio trio
            where trio.callForApplication.id = :callId
              and (select count(item) from TrioItem item where item.trio = trio) = 3
            """)
    long countCompleteTriosByCallId(@Param("callId") Long callId);
}
