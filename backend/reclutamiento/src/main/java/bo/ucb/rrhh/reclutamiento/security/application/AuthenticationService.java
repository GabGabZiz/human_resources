package bo.ucb.rrhh.reclutamiento.security.application;

import bo.ucb.rrhh.reclutamiento.security.api.dto.*;
import bo.ucb.rrhh.reclutamiento.security.domain.AppUser;
import bo.ucb.rrhh.reclutamiento.security.domain.AuthSession;
import bo.ucb.rrhh.reclutamiento.security.domain.PasswordResetToken;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.AuthSessionRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthenticationService {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppUserRepository users;
    private final AuthSessionRepository sessions;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final AppUserService userService;

    @Value("${app.security.session-hours:8}") private long sessionHours;
    @Value("${app.security.password-reset-minutes:30}") private long resetMinutes;
    @Value("${app.security.frontend-url:http://localhost:3000}") private String frontendUrl;
    @Value("${spring.mail.username:}") private String mailUsername;
    @Value("${spring.mail.password:}") private String mailPassword;
    @Value("${app.mail.from:}") private String mailFrom;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String identifier = request.identifier().trim().toLowerCase(Locale.ROOT);
        AppUser user = (identifier.contains("@")
                ? users.findByEmailIgnoreCase(identifier)
                : users.findByUsernameIgnoreCase(identifier)).orElseThrow(() ->
                new LoginRejectedException("email", "No existe una cuenta registrada con ese correo o usuario"));
        if (!Boolean.TRUE.equals(user.getStatus()) || !Boolean.TRUE.equals(user.getUserType().getStatus())) {
            throw new LoginRejectedException("email", "La cuenta está deshabilitada. Contacta a un administrador");
        }
        if (user.getFailedAttempts() != null && user.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            throw new SecurityConflictException("La cuenta está bloqueada por intentos fallidos. Recupera la contraseña para desbloquearla");
        }
        if (!passwordEncoder.matches(request.password(), user.getHashedPassword())) {
            user.setFailedAttempts((short) Math.min(MAX_FAILED_ATTEMPTS, (user.getFailedAttempts() == null ? 0 : user.getFailedAttempts()) + 1));
            users.saveAndFlush(user);
            throw new LoginRejectedException("password", "La contraseña es incorrecta");
        }
        user.setFailedAttempts((short) 0);
        users.save(user);
        String rawToken = token();
        OffsetDateTime now = OffsetDateTime.now();
        AuthSession session = new AuthSession();
        session.setUser(user);
        session.setTokenHash(hash(rawToken));
        session.setCreatedAt(now);
        session.setLastUsedAt(now);
        session.setExpiresAt(now.plusHours(sessionHours));
        sessions.saveAndFlush(session);
        return new LoginResponse(rawToken, session.getExpiresAt(), userService.toResponse(user));
    }

    @Transactional
    public AppUser authenticate(String rawToken) {
        AuthSession session = sessions.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(hash(rawToken), OffsetDateTime.now())
                .orElseThrow(NotAuthenticatedException::new);
        AppUser user = session.getUser();
        if (!Boolean.TRUE.equals(user.getStatus()) || !Boolean.TRUE.equals(user.getUserType().getStatus())) {
            throw new NotAuthenticatedException();
        }
        session.setLastUsedAt(OffsetDateTime.now());
        return user;
    }

    @Transactional
    public void logout(String rawToken) {
        sessions.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(hash(rawToken), OffsetDateTime.now())
                .ifPresent(session -> session.setRevokedAt(OffsetDateTime.now()));
    }

    @Transactional
    public void requestPasswordReset(PasswordResetRequest request) {
        users.findByEmailIgnoreCase(request.email().trim()).ifPresent(user -> {
            resetTokens.deleteByUserId(user.getId());
            String rawToken = token();
            OffsetDateTime now = OffsetDateTime.now();
            PasswordResetToken reset = new PasswordResetToken();
            reset.setUser(user);
            reset.setTokenHash(hash(rawToken));
            reset.setCreatedAt(now);
            reset.setExpiresAt(now.plusMinutes(resetMinutes));
            resetTokens.saveAndFlush(reset);
            sendResetEmail(user, rawToken);
        });
    }

    @Transactional
    public void confirmPasswordReset(PasswordResetConfirmRequest request) {
        PasswordResetToken reset = resetTokens.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(hash(request.token()), OffsetDateTime.now())
                .orElseThrow(() -> new SecurityConflictException("El enlace de recuperación es inválido o ha expirado"));
        AppUser user = reset.getUser();
        user.setHashedPassword(passwordEncoder.encode(request.password()));
        user.setFailedAttempts((short) 0);
        user.setStatus(true);
        reset.setUsedAt(OffsetDateTime.now());
        users.save(user);
    }

    private void sendResetEmail(AppUser user, String token) {
        String link = frontendUrl.replaceAll("/+$", "") + "/auth/reset-password?token=" + token;
        if (mailUsername == null || mailUsername.isBlank() || mailPassword == null || mailPassword.isBlank()) {
            log.warn("SMTP no configurado. Enlace de recuperación para {}: {}", user.getEmail(), link);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom == null || mailFrom.isBlank() ? mailUsername : mailFrom);
        message.setTo(user.getEmail());
        message.setSubject("Recuperación de contraseña - Recursos Humanos UCB");
        message.setText("Hola " + user.getFirstName() + ",\n\nUsa este enlace para crear una nueva contraseña:\n" + link
                + "\n\nEl enlace expira en " + resetMinutes + " minutos. Si no solicitaste el cambio, ignora este correo.");
        try { mailSender.send(message); }
        catch (MailException exception) { throw new SecurityConflictException("No fue posible enviar el correo de recuperación. Revisa la configuración SMTP"); }
    }

    private String token() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
    }
}
