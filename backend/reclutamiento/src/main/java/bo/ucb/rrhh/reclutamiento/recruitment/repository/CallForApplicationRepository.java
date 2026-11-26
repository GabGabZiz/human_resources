package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;

import java.time.LocalDate;

import java.util.List;
import java.util.Optional;

public interface CallForApplicationRepository extends JpaRepository<CallForApplication, Long> {
    List<CallForApplication> findAllByOrderByPublicationDateDescIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select call from CallForApplication call where call.id = :id")
    Optional<CallForApplication> findByIdForUpdate(@Param("id") Long id);

    @Query("select count(trio) from Trio trio where trio.callForApplication.id = :callId")
    long countTriosByCallId(@Param("callId") Long callId);

    long countByState(CallState state);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update CallForApplication call
            set call.state = :closedState
            where call.state = :openState
              and call.deadline < :today
            """)
    int closeExpiredCalls(
            @Param("today") LocalDate today,
            @Param("openState") CallState openState,
            @Param("closedState") CallState closedState
    );

    boolean existsByAcademicSubjectId(Long subjectId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update CallForApplication call
            set call.subjectCode = :code,
                call.subjectName = :name
            where call.academicSubject.id = :subjectId
            """)
    int synchronizeSubjectSnapshot(
            @Param("subjectId") Long subjectId,
            @Param("code") String code,
            @Param("name") String name
    );

    @Query("""
            select call from CallForApplication call
            where (:query is null or
                   lower(call.title) like lower(concat('%', :query, '%')) or
                   lower(call.callCode) like lower(concat('%', :query, '%')) or
                   lower(coalesce(call.subjectCode, '')) like lower(concat('%', :query, '%')) or
                   lower(call.subjectName) like lower(concat('%', :query, '%')) or
                   lower(call.description) like lower(concat('%', :query, '%')) or
                   lower(call.unit) like lower(concat('%', :query, '%')))
              and (:state is null or call.state = :state)
              and (:publicationFrom is null or call.publicationDate >= :publicationFrom)
              and (:deadlineTo is null or call.deadline <= :deadlineTo)
            """)
    Page<CallForApplication> search(
            @Param("query") String query,
            @Param("state") CallState state,
            @Param("publicationFrom") LocalDate publicationFrom,
            @Param("deadlineTo") LocalDate deadlineTo,
            Pageable pageable
    );
}
