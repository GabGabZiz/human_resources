package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationTag;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationTagId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostulationTagRepository extends JpaRepository<PostulationTag, PostulationTagId> {

    boolean existsByPostulationIdAndTagId(Long postulationId, Long tagId);

    @EntityGraph(attributePaths = "tag")
    List<PostulationTag> findByPostulationIdOrderByTagNameAsc(Long postulationId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from PostulationTag assignment
            where assignment.postulation.id = :postulationId and assignment.tag.id = :tagId
            """)
    int deleteAssignment(@Param("postulationId") Long postulationId, @Param("tagId") Long tagId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from PostulationTag assignment where assignment.tag.id = :tagId")
    int deleteAllByTagId(@Param("tagId") Long tagId);
}
