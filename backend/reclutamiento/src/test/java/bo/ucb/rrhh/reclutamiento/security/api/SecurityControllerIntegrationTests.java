package bo.ucb.rrhh.reclutamiento.security.api;

import bo.ucb.rrhh.reclutamiento.security.repository.UserTypeRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.AuthSessionRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.PasswordResetTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.security.enabled=true")
@AutoConfigureMockMvc
@Transactional
class SecurityControllerIntegrationTests {

    private static final String ADMIN_USERNAME = "admin.test";
    private static final String ADMIN_PASSWORD = "Admin123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserTypeRepository userTypeRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private AuthSessionRepository authSessionRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @BeforeEach
    void isolateBootstrapScenario() {
        authSessionRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        appUserRepository.deleteAll();
        appUserRepository.flush();
    }

    @Test
    void bootstrapsAdminAndAuthenticatesWithBasic() throws Exception {
        String adminId = setupAdmin();

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, basicAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(Long.parseLong(adminId)))
                .andExpect(jsonPath("$.username").value(ADMIN_USERNAME))
                .andExpect(jsonPath("$.userTypeName").value("ADMIN"))
                .andExpect(jsonPath("$.hashedPassword").doesNotExist());

        mockMvc.perform(post("/api/setup/admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setupJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflicto de seguridad"));
    }

    @Test
    void requiresAuthenticationAndEnforcesViewerPermissions() throws Exception {
        setupAdmin();

        mockMvc.perform(get("/api/calls"))
                .andExpect(status().isUnauthorized());

        Long viewerTypeId = userTypeRepository.findByNameIgnoreCase("VIEWER").orElseThrow().getId();
        createUser(viewerTypeId, "viewer.test", "viewer@example.test", "Viewer123!", true);
        String viewerAuthorization = basic("viewer.test", "Viewer123!");

        mockMvc.perform(get("/api/calls").header(HttpHeaders.AUTHORIZATION, viewerAuthorization))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/calls")
                        .header(HttpHeaders.AUTHORIZATION, viewerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminManagesUserTypesAndUsers() throws Exception {
        String adminId = setupAdmin();
        Long viewerTypeId = userTypeRepository.findByNameIgnoreCase("VIEWER").orElseThrow().getId();
        mockMvc.perform(delete("/api/user-types/{id}", viewerTypeId)
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin()))
                .andExpect(status().isConflict());

        MvcResult typeResult = mockMvc.perform(post("/api/user-types")
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"AUDITOR",
                                  "description":"Revisión de procesos",
                                  "status":true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String typeId = resourceIdFrom(typeResult);

        String userId = createUser(
                Long.parseLong(typeId), "auditor.test", "auditor@example.test", "Auditor123!", true
        );

        mockMvc.perform(put("/api/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(Long.parseLong(typeId), "auditor.test",
                                "auditor.nuevo@example.test", null, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("auditor.nuevo@example.test"));

        mockMvc.perform(delete("/api/user-types/{id}", typeId)
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin()))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/users/{id}", adminId)
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No puedes eliminar tu propia cuenta autenticada"));

        mockMvc.perform(delete("/api/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/user-types/{id}", typeId)
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectsDuplicateUsersAndInvalidPasswords() throws Exception {
        setupAdmin();
        Long recruiterTypeId = userTypeRepository.findByNameIgnoreCase("RECRUITER").orElseThrow().getId();
        createUser(recruiterTypeId, "recruiter.test", "recruiter@example.test", "Recruiter123!", true);

        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(recruiterTypeId, "RECRUITER.TEST",
                                "other@example.test", "Recruiter123!", true)))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(recruiterTypeId, "short.password",
                                "short@example.test", "123", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void identifiesTheIncorrectLoginField() throws Exception {
        setupAdmin();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier":"usuario.inexistente",
                                  "password":"Cualquier123!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.field").value("email"))
                .andExpect(jsonPath("$.detail").value("No existe una cuenta registrada con ese correo o usuario"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier":"admin.test",
                                  "password":"Incorrecta123!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.field").value("password"))
                .andExpect(jsonPath("$.detail").value("La contraseña es incorrecta"));
    }

    @Test
    void recruiterCannotAccessUsersOrAuditButCanUseOperationalModules() throws Exception {
        setupAdmin();
        Long recruiterTypeId = userTypeRepository.findByNameIgnoreCase("RECRUITER").orElseThrow().getId();
        createUser(recruiterTypeId, "manager.test", "manager@example.test", "Manager123!", true);
        String managerAuthorization = basic("manager.test", "Manager123!");

        mockMvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, managerAuthorization))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/audit-events").header(HttpHeaders.AUTHORIZATION, managerAuthorization))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/candidates").header(HttpHeaders.AUTHORIZATION, managerAuthorization))
                .andExpect(status().isOk());
    }

    @Test
    void disabledUserCannotAuthenticate() throws Exception {
        setupAdmin();
        Long viewerTypeId = userTypeRepository.findByNameIgnoreCase("VIEWER").orElseThrow().getId();
        createUser(viewerTypeId, "disabled.test", "disabled@example.test", "Disabled123!", false);

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, basic("disabled.test", "Disabled123!")))
                .andExpect(status().isUnauthorized());
    }

    private String setupAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/setup/admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setupJson()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", org.hamcrest.Matchers.matchesPattern("/api/users/\\d+")
                ))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createUser(
            Long typeId, String username, String email, String password, boolean status
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, basicAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(typeId, username, email, password, status)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String setupJson() {
        return """
                {
                  "firstName":"Administrador",
                  "lastName":"Principal",
                  "username":"%s",
                  "email":"admin.%s@example.test",
                  "password":"%s"
                }
                """.formatted(ADMIN_USERNAME, UUID.randomUUID(), ADMIN_PASSWORD);
    }

    private String userJson(
            Long typeId, String username, String email, String password, boolean status
    ) {
        String passwordProperty = password == null ? "" : ",\"password\":\"" + password + "\"";
        return """
                {
                  "userTypeId":%d,
                  "firstName":"Usuario",
                  "lastName":"Prueba",
                  "username":"%s",
                  "email":"%s",
                  "gender":"NO_ESPECIFICADO",
                  "status":%s%s
                }
                """.formatted(typeId, username, email, status, passwordProperty);
    }

    private String basicAdmin() {
        return basic(ADMIN_USERNAME, ADMIN_PASSWORD);
    }

    private String basic(String username, String password) {
        String credentials = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
