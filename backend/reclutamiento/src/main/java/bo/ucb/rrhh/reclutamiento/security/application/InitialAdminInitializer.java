package bo.ucb.rrhh.reclutamiento.security.application;

import bo.ucb.rrhh.reclutamiento.security.domain.AppUser;
import bo.ucb.rrhh.reclutamiento.security.domain.UserType;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.UserTypeRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @RequiredArgsConstructor @Slf4j
public class InitialAdminInitializer implements ApplicationRunner {
    private final AppUserRepository users;
    private final UserTypeRepository userTypes;
    private final PasswordEncoder passwordEncoder;
    private final AuditMetadataProvider auditMetadataProvider;
    @Value("${app.initial-admin.first-name:Super}") private String firstName;
    @Value("${app.initial-admin.last-name:Administrador}") private String lastName;
    @Value("${app.initial-admin.username:superadmin}") private String username;
    @Value("${app.initial-admin.email:gabriela.zizold@ucb.edu.bo}") private String email;
    @Value("${app.initial-admin.password:}") private String password;

    @Override @Transactional public void run(ApplicationArguments args) {
        if (users.existsByUsernameIgnoreCase(username)) return;
        if (password == null || password.isBlank()) { log.warn("No se creó el administrador inicial: configura INITIAL_ADMIN_PASSWORD"); return; }
        UserType admin = userTypes.findByNameIgnoreCase("ADMIN").orElseThrow(() -> new IllegalStateException("No existe el tipo ADMIN"));
        AppUser user = new AppUser();
        user.setUserType(admin); user.setFirstName(firstName.trim()); user.setLastName(lastName.trim());
        user.setUsername(username.trim().toLowerCase()); user.setEmail(email.trim().toLowerCase());
        user.setHashedPassword(passwordEncoder.encode(password)); user.setFailedAttempts((short) 0); user.setStatus(true);
        auditMetadataProvider.applyTo(user); users.saveAndFlush(user);
        log.info("Administrador inicial creado con usuario {}", user.getUsername());
    }
}
