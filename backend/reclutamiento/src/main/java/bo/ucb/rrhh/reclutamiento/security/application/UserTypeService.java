package bo.ucb.rrhh.reclutamiento.security.application;

import bo.ucb.rrhh.reclutamiento.security.api.dto.UserTypeRequest;
import bo.ucb.rrhh.reclutamiento.security.api.dto.UserTypeResponse;
import bo.ucb.rrhh.reclutamiento.security.domain.UserType;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.UserTypeRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserTypeService {

    private final UserTypeRepository userTypeRepository;
    private final AppUserRepository userRepository;
    private final AuditMetadataProvider auditMetadataProvider;

    @Transactional
    public UserTypeResponse create(UserTypeRequest request) {
        String name = normalizeName(request.name());
        if (userTypeRepository.existsByNameIgnoreCase(name)) {
            throw duplicate(name);
        }
        UserType type = new UserType();
        applyFields(type, request, name);
        auditMetadataProvider.applyTo(type);
        try {
            return toResponse(userTypeRepository.saveAndFlush(type));
        } catch (DataIntegrityViolationException exception) {
            throw duplicate(name);
        }
    }

    public List<UserTypeResponse> findAll() {
        return userTypeRepository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    public UserTypeResponse findById(Long id) {
        return toResponse(findType(id));
    }

    @Transactional
    public UserTypeResponse update(Long id, UserTypeRequest request) {
        UserType type = findType(id);
        String name = normalizeName(request.name());
        if (isSystemType(type.getName())
                && (!type.getName().equals(name) || !request.status())) {
            throw new SecurityConflictException(
                    "Los tipos ADMIN, RECRUITER y VIEWER no pueden renombrarse ni desactivarse"
            );
        }
        if (userTypeRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicate(name);
        }
        applyFields(type, request, name);
        return toResponse(userTypeRepository.saveAndFlush(type));
    }

    @Transactional
    public void delete(Long id) {
        UserType type = findType(id);
        if (isSystemType(type.getName())) {
            throw new SecurityConflictException(
                    "Los tipos ADMIN, RECRUITER y VIEWER no pueden eliminarse"
            );
        }
        if (userRepository.existsByUserTypeId(id)) {
            throw new SecurityConflictException(
                    "El tipo de usuario " + id + " está asignado a una o más cuentas"
            );
        }
        userTypeRepository.delete(type);
        userTypeRepository.flush();
    }

    UserType findType(Long id) {
        return userTypeRepository.findById(id)
                .orElseThrow(() -> new SecurityResourceNotFoundException(
                        "No existe el tipo de usuario con identificador " + id
                ));
    }

    UserType findAdminType() {
        return userTypeRepository.findByNameIgnoreCase("ADMIN")
                .orElseThrow(() -> new SecurityResourceNotFoundException(
                        "No se encontró el tipo de usuario ADMIN"
                ));
    }

    private void applyFields(UserType type, UserTypeRequest request, String name) {
        type.setName(name);
        type.setDescription(trimToNull(request.description()));
        type.setStatus(request.status());
    }

    private UserTypeResponse toResponse(UserType type) {
        return new UserTypeResponse(
                type.getId(), type.getName(), type.getDescription(), type.getStatus(), type.getTxDate()
        );
    }

    private String normalizeName(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SecurityConflictException duplicate(String name) {
        return new SecurityConflictException("Ya existe un tipo de usuario llamado " + name);
    }

    private boolean isSystemType(String name) {
        return "ADMIN".equals(name) || "RECRUITER".equals(name) || "VIEWER".equals(name);
    }
}
