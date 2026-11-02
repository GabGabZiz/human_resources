package bo.ucb.rrhh.reclutamiento.security.api;

import bo.ucb.rrhh.reclutamiento.security.api.dto.CreateUserRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.SetupAdminRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.UpdateUserRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.UserResponse;
import bo.ucb.rrhh.reclutamiento.security.application.AppUserService;
import bo.ucb.rrhh.reclutamiento.security.application.NotAuthenticatedException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AppUserController {

    private final AppUserService userService;

    @PostMapping("/setup/admin")
    public ResponseEntity<UserResponse> setupAdmin(@Valid @RequestBody SetupAdminRequest request) {
        UserResponse user = userService.setupAdmin(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @GetMapping("/auth/me")
    public UserResponse me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new NotAuthenticatedException();
        }
        return userService.findByUsername(authentication.getName());
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse user = userService.create(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @GetMapping("/users")
    public List<UserResponse> findAll() {
        return userService.findAll();
    }

    @GetMapping("/users/{id}")
    public UserResponse findById(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PutMapping("/users/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Principal principal) {
        userService.delete(id, principal == null ? null : principal.getName());
        return ResponseEntity.noContent().build();
    }
}
