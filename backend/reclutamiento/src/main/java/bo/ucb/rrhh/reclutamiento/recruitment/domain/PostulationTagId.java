package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class PostulationTagId implements Serializable {
    @Column(name = "id_postulation") private Long postulationId;
    @Column(name = "id_tag") private Long tagId;
}

