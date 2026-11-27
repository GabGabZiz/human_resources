package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioItemCriterionResult;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TrioItemCriterionResultRepository extends JpaRepository<TrioItemCriterionResult, Long> {
    @EntityGraph(attributePaths = {"criterion", "trioItem"})
    List<TrioItemCriterionResult> findByTrioItemIdOrderByCriterionIdAsc(Long trioItemId);

    // Keep the persistence context attached while recalculating the trio item.
    // Clearing it here detached the postulation and its call requirements, which
    // caused a LazyInitializationException when a trio was created.
    @Modifying(flushAutomatically = true)
    @Query("delete from TrioItemCriterionResult result where result.trioItem.id = :itemId")
    int deleteAllByTrioItemId(@Param("itemId") Long itemId);
}
