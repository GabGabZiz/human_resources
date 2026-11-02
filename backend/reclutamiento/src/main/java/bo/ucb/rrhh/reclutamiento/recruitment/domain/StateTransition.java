package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "state_transition")
@Getter
@Setter
@NoArgsConstructor
public class StateTransition {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_state_transition") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_postulation", nullable = false,
            foreignKey = @ForeignKey(name = "fk_state_transition_postulation"))
    private Postulation postulation;

    @Enumerated(EnumType.STRING)
    @Column(name = "state_from", length = 30) private PostulationState stateFrom;
    @Enumerated(EnumType.STRING)
    @Column(name = "state_to", nullable = false, length = 30) private PostulationState stateTo;
    @Column(columnDefinition = "text") private String motive;

    @CreationTimestamp
    @Column(name = "transition_date", nullable = false, updatable = false)
    private OffsetDateTime transitionDate;
}

