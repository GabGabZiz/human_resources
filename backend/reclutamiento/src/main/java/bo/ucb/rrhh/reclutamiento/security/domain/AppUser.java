package bo.ucb.rrhh.reclutamiento.security.domain;

import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "app_user", uniqueConstraints = {
        @UniqueConstraint(name = "uq_app_user_username", columnNames = "username"),
        @UniqueConstraint(name = "uq_app_user_email", columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
public class AppUser extends AuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_user") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_user_type", nullable = false,
            foreignKey = @ForeignKey(name = "fk_app_user_type"))
    private UserType userType;

    @Column(name = "first_name", nullable = false, length = 100) private String firstName;
    @Column(name = "last_name", nullable = false, length = 150) private String lastName;
    @Column(nullable = false, length = 100) private String username;
    @Column(nullable = false, length = 254) private String email;
    @Column(name = "failed_attempts", nullable = false) private Short failedAttempts = 0;
    @Column(length = 30) private String gender;
    @Column(name = "hashed_password", nullable = false, length = 255) private String hashedPassword;
    @Column(nullable = false) private Boolean status = true;
}
