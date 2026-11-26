package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDuplicateCase;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDuplicateStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CandidateDuplicateCaseRepository extends JpaRepository<CandidateDuplicateCase, Long> {

    @EntityGraph(attributePaths = {"candidateA", "candidateB", "primaryCandidate"})
    List<CandidateDuplicateCase> findAllByOrderByStatusAscMatchScoreDescIdDesc();

    @EntityGraph(attributePaths = {"candidateA", "candidateB", "primaryCandidate"})
    @Query("""
            select duplicate from CandidateDuplicateCase duplicate
            where duplicate.candidateA.id = :candidateId or duplicate.candidateB.id = :candidateId
            order by duplicate.status asc, duplicate.matchScore desc, duplicate.id desc
            """)
    List<CandidateDuplicateCase> findAllByCandidateId(@Param("candidateId") Long candidateId);

    Optional<CandidateDuplicateCase> findByCandidateAIdAndCandidateBId(Long candidateAId, Long candidateBId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"candidateA", "candidateB", "primaryCandidate"})
    @Query("select duplicate from CandidateDuplicateCase duplicate where duplicate.id = :id")
    Optional<CandidateDuplicateCase> findDetailedByIdForUpdate(@Param("id") Long id);

    @Query("""
            select duplicate from CandidateDuplicateCase duplicate
            where duplicate.status = :status
              and (duplicate.candidateA.id = :candidateId or duplicate.candidateB.id = :candidateId)
            """)
    List<CandidateDuplicateCase> findByStatusAndCandidateId(
            @Param("status") CandidateDuplicateStatus status,
            @Param("candidateId") Long candidateId
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from CandidateDuplicateCase duplicate
            where duplicate.candidateA.id = :candidateId
               or duplicate.candidateB.id = :candidateId
               or duplicate.primaryCandidate.id = :candidateId
            """)
    int deleteAllByCandidateId(@Param("candidateId") Long candidateId);
}
