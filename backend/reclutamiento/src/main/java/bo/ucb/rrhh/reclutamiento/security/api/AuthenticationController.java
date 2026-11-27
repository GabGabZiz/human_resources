package bo.ucb.rrhh.reclutamiento.security.api;

import bo.ucb.rrhh.reclutamiento.audit.web.AuditRequestAttributes;
import bo.ucb.rrhh.reclutamiento.security.api.dto.*;
import bo.ucb.rrhh.reclutamiento.security.application.AppUserService;
import bo.ucb.rrhh.reclutamiento.security.application.AuthenticationService;
import bo.ucb.rrhh.reclutamiento.security.application.NotAuthenticatedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthenticationController {
    private final AuthenticationService authenticationService;
    private final AppUserService userService;

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        LoginResponse response = authenticationService.login(request);
        servletRequest.setAttribute(
                AuditRequestAttributes.AUTHENTICATED_USERNAME,
                response.user().username()
        );
        return response;
    }
    @PostMapping("/logout") public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            authenticationService.logout(authorization.substring(7).trim());
        }
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/me") public UserResponse me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) throw new NotAuthenticatedException();
        return userService.findByUsername(authentication.getName());
    }
    @PostMapping("/password-reset/request") public ResponseEntity<Map<String, String>> requestReset(@Valid @RequestBody PasswordResetRequest request) {
        authenticationService.requestPasswordReset(request);
        return ResponseEntity.accepted().body(Map.of("message", "Si el correo está registrado, recibirás un enlace de recuperación."));
    }
    @PostMapping("/password-reset/confirm") public Map<String, String> confirmReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
        authenticationService.confirmPasswordReset(request);
        return Map.of("message", "Contraseña actualizada correctamente.");
    }
}
