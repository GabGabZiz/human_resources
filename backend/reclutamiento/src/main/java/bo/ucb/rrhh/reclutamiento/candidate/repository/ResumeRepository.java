package bo.ucb.rrhh.reclutamiento.candidate.repository;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    @EntityGraph(attributePaths = "candidate")
    List<Resume> findByCandidateIdOrderByVersionDesc(Long candidateId);

    @Query("""
            select coalesce(max(resume.version), 0)
            from Resume resume
            where resume.candidate.id = :candidateId
            """)
    int findMaxVersionByCandidateId(@Param("candidateId") Long candidateId);

    @Query("""
            select resume
            from Resume resume
            join fetch resume.candidate
            where resume.id = :id
            """)
    Optional<Resume> findDetailsById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select resume from Resume resume where resume.id = :id")
    Optional<Resume> findByIdForUpdate(@Param("id") Long id);
}
