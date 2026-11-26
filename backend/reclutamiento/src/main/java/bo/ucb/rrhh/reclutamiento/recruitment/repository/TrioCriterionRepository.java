package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioCriterion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrioCriterionRepository extends JpaRepository<TrioCriterion, Long> {
    @EntityGraph(attributePaths = "trio")
    List<TrioCriterion> findByTrioIdOrderByIdAsc(Long trioId);
}
