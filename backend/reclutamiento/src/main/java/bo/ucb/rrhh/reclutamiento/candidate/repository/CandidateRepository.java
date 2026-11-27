package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.List;
import java.util.Collection;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    Page<Candidate> findAllByActiveTrue(Pageable pageable);

    List<Candidate> findAllByActiveTrueOrderByIdAsc();

    long countByActiveTrue();

    boolean existsByDocumentTypeAndDocumentNumber(String documentType, String documentNumber);

    boolean existsByDocumentTypeAndDocumentNumberAndIdNot(
            String documentType,
            String documentNumber,
            Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select candidate from Candidate candidate where candidate.id = :id")
    Optional<Candidate> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select candidate from Candidate candidate where candidate.id in :ids order by candidate.id")
    List<Candidate> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    @Query("""
            select candidate from Candidate candidate
            where candidate.active = true
              and (:query = '' or
                   lower(concat(candidate.names, ' ', candidate.firstLastName, ' ',
                       coalesce(candidate.secondLastName, ''))) like concat('%', lower(:query), '%') or
                   lower(candidate.documentNumber) like concat('%', lower(:query), '%') or
                   lower(coalesce(candidate.email, '')) like concat('%', lower(:query), '%'))
              and (:documentType = '' or candidate.documentType = :documentType)
            """)
    Page<Candidate> search(
            @Param("query") String query,
            @Param("documentType") String documentType,
            Pageable pageable
    );
}
