package bo.ucb.rrhh.reclutamiento.security.api;

import bo.ucb.rrhh.reclutamiento.security.api.dto.UserTypeRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.UserTypeResponse;
import bo.ucb.rrhh.reclutamiento.security.application.UserTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/user-types")
@RequiredArgsConstructor
public class UserTypeController {

    private final UserTypeService userTypeService;

    @PostMapping
    public ResponseEntity<UserTypeResponse> create(@Valid @RequestBody UserTypeRequest request) {
        UserTypeResponse type = userTypeService.create(request);
        return ResponseEntity.created(URI.create("/api/user-types/" + type.id())).body(type);
    }

    @GetMapping
    public List<UserTypeResponse> findAll() {
        return userTypeService.findAll();
    }

    @GetMapping("/{id}")
    public UserTypeResponse findById(@PathVariable Long id) {
        return userTypeService.findById(id);
    }

    @PutMapping("/{id}")
    public UserTypeResponse update(@PathVariable Long id, @Valid @RequestBody UserTypeRequest request) {
        return userTypeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userTypeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
