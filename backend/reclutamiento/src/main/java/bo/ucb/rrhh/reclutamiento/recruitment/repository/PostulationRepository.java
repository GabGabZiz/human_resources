package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;

import java.math.BigDecimal;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface PostulationRepository extends JpaRepository<Postulation, Long> {

    @EntityGraph(attributePaths = {"resume", "resume.candidate", "callForApplication"})
    List<Postulation> findByStateInOrderByCallForApplicationIdAscRegisterDateAsc(
            Collection<PostulationState> states
    );

    boolean existsByResumeCandidateIdAndCallForApplicationId(Long candidateId, Long callId);

    boolean existsByCallForApplicationId(Long callId);

    @Query("""
            select count(postulation)
            from Postulation postulation
            where postulation.resume.candidate.id = :secondaryCandidateId
              and exists (
                  select other.id
                  from Postulation other
                  where other.resume.candidate.id = :primaryCandidateId
                    and other.callForApplication.id = postulation.callForApplication.id
              )
            """)
    long countOverlappingCalls(
            @Param("primaryCandidateId") Long primaryCandidateId,
            @Param("secondaryCandidateId") Long secondaryCandidateId
    );

    @EntityGraph(attributePaths = {"resume", "resume.candidate", "callForApplication"})
    List<Postulation> findByCallForApplicationIdOrderByRegisterDateDesc(Long callId);

    @EntityGraph(attributePaths = {"resume", "resume.candidate", "callForApplication"})
    Optional<Postulation> findDetailedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"resume", "resume.candidate", "callForApplication"})
    @Query("select postulation from Postulation postulation where postulation.id = :id")
    Optional<Postulation> findDetailedByIdForUpdate(@Param("id") Long id);

    @Query("select count(item) from TrioItem item where item.postulation.id = :postulationId")
    long countTrioItemsByPostulationId(@Param("postulationId") Long postulationId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Postulation postulation where postulation.id = :id")
    int deleteDirectById(@Param("id") Long id);

    long countByState(PostulationState state);

    long countByCallForApplicationId(Long callId);

    long countByCallForApplicationIdAndState(Long callId, PostulationState state);

    @Query("select avg(postulation.rulesScore) from Postulation postulation where postulation.callForApplication.id = :callId")
    Double averageRulesScoreByCallId(@Param("callId") Long callId);

    @EntityGraph(attributePaths = {"resume", "resume.candidate", "callForApplication"})
    @Query("""
            select postulation from Postulation postulation
            where (:callId is null or postulation.callForApplication.id = :callId)
              and (:state is null or postulation.state = :state)
              and (:query = '' or
                   lower(concat(postulation.resume.candidate.names, ' ',
                       postulation.resume.candidate.firstLastName, ' ',
                       coalesce(postulation.resume.candidate.secondLastName, ''))) like concat('%', lower(:query), '%') or
                   lower(postulation.resume.candidate.documentNumber) like concat('%', lower(:query), '%') or
                   lower(postulation.callForApplication.title) like concat('%', lower(:query), '%'))
              and (:minimumScore is null or postulation.rulesScore >= :minimumScore)
              and (:maximumScore is null or postulation.rulesScore <= :maximumScore)
            """)
    Page<Postulation> search(
            @Param("callId") Long callId,
            @Param("state") PostulationState state,
            @Param("query") String query,
            @Param("minimumScore") BigDecimal minimumScore,
            @Param("maximumScore") BigDecimal maximumScore,
            Pageable pageable
    );
}
