package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "postulation_tag")
@Getter
@Setter
@NoArgsConstructor
public class PostulationTag {
    @EmbeddedId
    private PostulationTagId id;

    @MapsId("postulationId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_postulation", nullable = false,
            foreignKey = @ForeignKey(name = "fk_postulation_tag_postulation"))
    private Postulation postulation;

    @MapsId("tagId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tag", nullable = false,
            foreignKey = @ForeignKey(name = "fk_postulation_tag_tag"))
    private Tag tag;

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private OffsetDateTime assignedAt;
}

