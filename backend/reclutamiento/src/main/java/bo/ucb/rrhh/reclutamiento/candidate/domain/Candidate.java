package bo.ucb.rrhh.reclutamiento.candidate.domain;

import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(
        name = "candidate",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_candidate_document",
                columnNames = {"document_type", "document_number"}
        ),
        indexes = @Index(name = "idx_candidate_email", columnList = "email")
)
@Getter
@Setter
@NoArgsConstructor
public class Candidate extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_candidate")
    private Long id;

    @Column(name = "first_last_name", nullable = false, length = 100)
    private String firstLastName;

    @Column(name = "second_last_name", length = 100)
    private String secondLastName;

    @Column(nullable = false, length = 150)
    private String names;

    @Column(name = "married_last_name", length = 100)
    private String marriedLastName;

    @Column(name = "document_type", nullable = false, length = 30)
    private String documentType;

    @Column(name = "document_number", nullable = false, length = 50)
    private String documentNumber;

    @Column(name = "document_issued_in", length = 50)
    private String documentIssuedIn;

    @Column(length = 30)
    private String gender;

    @Column(name = "marital_status", length = 30)
    private String maritalStatus;

    @Column(nullable = false)
    private LocalDate birthdate;

    @Column(name = "birth_place", length = 150)
    private String birthPlace;

    @Column(length = 80)
    private String nationality;

    @Column(length = 255)
    private String address;

    @Column(length = 100)
    private String zone;

    @Column(name = "pension_fund", length = 100)
    private String pensionFund;

    @Column(name = "home_telephone", length = 30)
    private String homeTelephone;

    @Column(length = 30)
    private String cellphone;

    @Column(length = 254)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CandidateAvailability availability = CandidateAvailability.NOT_SPECIFIED;

    @Column(name = "available_from")
    private LocalDate availableFrom;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "merged_into_candidate_id",
            foreignKey = @ForeignKey(name = "fk_candidate_merged_into"))
    private Candidate mergedInto;
}

