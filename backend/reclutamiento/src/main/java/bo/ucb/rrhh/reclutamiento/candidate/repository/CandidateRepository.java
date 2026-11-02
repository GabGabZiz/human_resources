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

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    boolean existsByDocumentTypeAndDocumentNumber(String documentType, String documentNumber);

    boolean existsByDocumentTypeAndDocumentNumberAndIdNot(
            String documentType,
            String documentNumber,
            Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select candidate from Candidate candidate where candidate.id = :id")
    Optional<Candidate> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select candidate from Candidate candidate
            where (:query is null or
                   lower(concat(candidate.names, ' ', candidate.firstLastName, ' ',
                       coalesce(candidate.secondLastName, ''))) like lower(concat('%', :query, '%')) or
                   lower(candidate.documentNumber) like lower(concat('%', :query, '%')) or
                   lower(coalesce(candidate.email, '')) like lower(concat('%', :query, '%')))
              and (:documentType is null or lower(candidate.documentType) = lower(:documentType))
            """)
    Page<Candidate> search(
            @Param("query") String query,
            @Param("documentType") String documentType,
            Pageable pageable
    );
}
