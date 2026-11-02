package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "call_for_application")
@Getter
@Setter
@NoArgsConstructor
public class CallForApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_call_for_application") private Long id;
    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, columnDefinition = "text") private String description;
    @Column(nullable = false, columnDefinition = "text") private String requirements;
    @Column(nullable = false, length = 150) private String unit;
    @Column(name = "publication_date", nullable = false) private LocalDate publicationDate;
    @Column(nullable = false) private LocalDate deadline;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30) private CallState state;
}

