package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TrioItemRepository extends JpaRepository<TrioItem, Long> {

    @EntityGraph(attributePaths = {
            "trio", "trio.callForApplication", "postulation",
            "postulation.resume", "postulation.resume.candidate"
    })
    List<TrioItem> findByTrioIdOrderByScoreDescIdAsc(Long trioId);

    @EntityGraph(attributePaths = {
            "trio", "trio.callForApplication", "postulation",
            "postulation.resume", "postulation.resume.candidate"
    })
    Optional<TrioItem> findDetailedById(Long id);

    @EntityGraph(attributePaths = {
            "trio", "trio.callForApplication", "postulation",
            "postulation.resume", "postulation.resume.candidate"
    })
    List<TrioItem> findByPostulationId(Long postulationId);

    @EntityGraph(attributePaths = {
            "trio", "trio.callForApplication", "postulation",
            "postulation.resume", "postulation.resume.candidate"
    })
    List<TrioItem> findByTrioCallForApplicationId(Long callId);

    boolean existsByTrioIdAndPostulationId(Long trioId, Long postulationId);

    long countByTrioId(Long trioId);

    long countByPostulationId(Long postulationId);

    boolean existsByPostulationIdAndTrioStatus(Long postulationId,
                                               bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus status);

    @Query("select item.postulation.id from TrioItem item where item.trio.id = :trioId")
    List<Long> findPostulationIdsByTrioId(@Param("trioId") Long trioId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TrioItem item where item.trio.id = :trioId")
    int deleteAllDirectByTrioId(@Param("trioId") Long trioId);
}
