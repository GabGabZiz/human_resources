package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "trio_observation")
@Getter
@Setter
@NoArgsConstructor
public class TrioObservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_trio_observation") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_trio", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_observation_trio"))
    private Trio trio;

    @Column(nullable = false, length = 200) private String author;
    @Column(nullable = false, columnDefinition = "text") private String text;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
