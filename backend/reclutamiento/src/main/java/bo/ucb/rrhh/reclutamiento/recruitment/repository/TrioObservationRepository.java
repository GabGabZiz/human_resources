package bo.ucb.rrhh.reclutamiento.recruitment.repository;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioObservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrioObservationRepository extends JpaRepository<TrioObservation, Long> {
    @EntityGraph(attributePaths = "trio")
    List<TrioObservation> findByTrioIdOrderByCreatedAtDescIdDesc(Long trioId);
}
