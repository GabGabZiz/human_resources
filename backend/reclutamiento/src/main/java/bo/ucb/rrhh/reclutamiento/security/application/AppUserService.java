package bo.ucb.rrhh.reclutamiento.security.application;

import bo.ucb.rrhh.reclutamiento.security.api.dto.CreateUserRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.SetupAdminRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.UpdateUserRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.UserResponse;
import bo.ucb.rrhh.reclutamiento.security.domain.AppUser;
import bo.ucb.rrhh.reclutamiento.security.domain.UserType;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppUserService {

    private final AppUserRepository userRepository;
    private final UserTypeService userTypeService;
    private final PasswordEncoder passwordEncoder;
    private final AuditMetadataProvider auditMetadataProvider;

    @Transactional
    public UserResponse setupAdmin(SetupAdminRequest request) {
        if (userRepository.count() > 0) {
            throw new SecurityConflictException("La cuenta administradora inicial ya fue configurada");
        }
        UserType adminType = userTypeService.findAdminType();
        AppUser user = new AppUser();
        user.setUserType(adminType);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setUsername(normalize(request.username()));
        user.setEmail(normalize(request.email()));
        user.setHashedPassword(passwordEncoder.encode(request.password()));
        user.setFailedAttempts((short) 0);
        user.setStatus(true);
        auditMetadataProvider.applyTo(user);
        validateUnique(user.getUsername(), user.getEmail(), null);
        return save(user);
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        UserType type = activeType(request.userTypeId());
        AppUser user = new AppUser();
        user.setUserType(type);
        user.setFailedAttempts((short) 0);
        user.setHashedPassword(passwordEncoder.encode(request.password()));
        applyFields(user, request.firstName(), request.lastName(), request.username(),
                request.email(), request.gender(), request.status());
        validateUnique(user.getUsername(), user.getEmail(), null);
        auditMetadataProvider.applyTo(user);
        return save(user);
    }

    public List<UserResponse> findAll() {
        return userRepository.findAllByOrderByUsernameAsc().stream().map(this::toResponse).toList();
    }

    public UserResponse findById(Long id) {
        return toResponse(findUser(id));
    }

    public UserResponse findByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .map(this::toResponse)
                .orElseThrow(() -> new SecurityResourceNotFoundException(
                        "No existe el usuario " + username
                ));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        AppUser user = findUser(id);
        UserType type = activeType(request.userTypeId());
        preventRemovingLastAdministrator(user, type, request.status());
        String username = normalize(request.username());
        String email = normalize(request.email());
        validateUnique(username, email, id);
        user.setUserType(type);
        applyFields(user, request.firstName(), request.lastName(), username,
                email, request.gender(), request.status());
        if (request.password() != null && !request.password().isBlank()) {
            user.setHashedPassword(passwordEncoder.encode(request.password()));
        }
        if (request.status()) {
            user.setFailedAttempts((short) 0);
        }
        return save(user);
    }

    @Transactional
    public void delete(Long id, String currentUsername) {
        AppUser user = findUser(id);
        if (currentUsername != null && user.getUsername().equalsIgnoreCase(currentUsername)) {
            throw new SecurityConflictException("No puedes eliminar tu propia cuenta autenticada");
        }
        preventRemovingLastAdministrator(user, null, false);
        userRepository.delete(user);
        userRepository.flush();
    }

    private void preventRemovingLastAdministrator(AppUser current, UserType requestedType, boolean requestedStatus) {
        boolean isActiveAdmin = Boolean.TRUE.equals(current.getStatus())
                && "ADMIN".equalsIgnoreCase(current.getUserType().getName());
        boolean remainsActiveAdmin = requestedType != null
                && "ADMIN".equalsIgnoreCase(requestedType.getName())
                && requestedStatus;
        if (isActiveAdmin && !remainsActiveAdmin
                && userRepository.countByUserTypeNameIgnoreCaseAndStatusTrue("ADMIN") <= 1) {
            throw new SecurityConflictException("Debe existir al menos un administrador activo");
        }
    }

    private void applyFields(
            AppUser user, String firstName, String lastName, String username,
            String email, String gender, Boolean status
    ) {
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setUsername(normalize(username));
        user.setEmail(normalize(email));
        user.setGender(trimToNull(gender));
        user.setStatus(status);
    }

    private UserType activeType(Long id) {
        UserType type = userTypeService.findType(id);
        if (!type.getStatus()) {
            throw new SecurityConflictException("El tipo de usuario " + id + " está inactivo");
        }
        return type;
    }

    private AppUser findUser(Long id) {
        return userRepository.findDetailedById(id)
                .orElseThrow(() -> new SecurityResourceNotFoundException(
                        "No existe el usuario con identificador " + id
                ));
    }

    private void validateUnique(String username, String email, Long excludedId) {
        boolean usernameExists = excludedId == null
                ? userRepository.existsByUsernameIgnoreCase(username)
                : userRepository.existsByUsernameIgnoreCaseAndIdNot(username, excludedId);
        if (usernameExists) {
            throw new SecurityConflictException("Ya existe un usuario con el nombre " + username);
        }
        boolean emailExists = excludedId == null
                ? userRepository.existsByEmailIgnoreCase(email)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(email, excludedId);
        if (emailExists) {
            throw new SecurityConflictException("Ya existe un usuario con el correo " + email);
        }
    }

    private UserResponse save(AppUser user) {
        try {
            return toResponse(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new SecurityConflictException("El nombre de usuario o correo ya está registrado");
        }
    }

    public UserResponse toResponse(AppUser user) {
        return new UserResponse(
                user.getId(), user.getUserType().getId(), user.getUserType().getName(),
                user.getFirstName(), user.getLastName(), user.getUsername(), user.getEmail(),
                user.getGender(), user.getFailedAttempts(), user.getStatus(), user.getTxDate()
        );
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
