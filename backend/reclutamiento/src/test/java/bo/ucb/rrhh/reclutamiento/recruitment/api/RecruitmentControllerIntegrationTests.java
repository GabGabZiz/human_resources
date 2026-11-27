package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicDepartment;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicSubject;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AcademicDepartmentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AcademicSubjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RecruitmentControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AcademicDepartmentRepository departmentRepository;

    @Autowired
    private AcademicSubjectRepository subjectRepository;

    @Test
    void managesCallsAndTheirStateCycle() throws Exception {
        String callId = createCall("draft");

        mockMvc.perform(get("/api/calls/{id}", callId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Docente de Ingeniería de Software"))
                .andExpect(jsonPath("$.state").value("draft"));

        mockMvc.perform(get("/api/calls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + callId + ")]").exists());

        mockMvc.perform(put("/api/calls/{id}", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(callJson("open", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("open"));

        mockMvc.perform(put("/api/calls/{id}", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(callJson("closed", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("closed"));

        mockMvc.perform(delete("/api/calls/{id}", callId))
                .andExpect(status().isNoContent());
    }

    @Test
    void storesStructuredEligibilityParametersForCalls() throws Exception {
        LocalDate publicationDate = LocalDate.now();
        String callCode = "30H-" + UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {
                  "title": "Convocatoria docente Fundamentos de Marketing",
                  "description": "Recepción de postulaciones docentes",
                  "requirements": "Parámetros tomados de la planilla institucional",
                  "unit": "Ingeniería Comercial",
                  "publicationDate": "%s",
                  "deadline": "%s",
                  "state": "draft",
                  "callCode": "%s",
                  "subjectCode": "ICO-111",
                  "subjectName": "Fundamentos de Marketing",
                  "minimumProfessionalExperienceMonths": 36,
                  "minimumTeachingExperienceMonths": 24,
                  "higherEducationDiplomaRequired": true,
                  "cvFormatVersion": "V.24",
                  "subjectPlanFormatVersion": "V.24",
                  "academicRequirements": [
                    {"type":"undergraduate","description":"Ingeniería Comercial","required":true,"sortOrder":0},
                    {"type":"undergraduate","description":"Marketing","required":true,"sortOrder":1},
                    {"type":"postgraduate","description":"Maestría en Marketing","required":false,"sortOrder":2}
                  ],
                  "documentRequirements": [
                    {"code":"ucb_resume","label":"Hoja de vida formato UCB","required":true,"formatVersion":"V.24","sortOrder":0},
                    {"code":"identity_copy","label":"Fotocopia del carnet de identidad","required":true,"sortOrder":1}
                  ]
                }
                """.formatted(publicationDate, publicationDate.plusDays(30), callCode);

        MvcResult created = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.callCode").value(callCode))
                .andExpect(jsonPath("$.subjectCode").value("ICO-111"))
                .andExpect(jsonPath("$.minimumProfessionalExperienceMonths").value(36))
                .andExpect(jsonPath("$.academicRequirements.length()").value(3))
                .andExpect(jsonPath("$.documentRequirements.length()").value(2))
                .andReturn();

        mockMvc.perform(put("/api/calls/{id}", resourceIdFrom(created))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("\"state\": \"draft\"", "\"state\": \"open\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("open"))
                .andExpect(jsonPath("$.academicRequirements[0].description")
                        .value("Ingeniería Comercial"));
    }

    @Test
    void listsDepartmentSubjectsAndLinksThemToTheCall() throws Exception {
        AcademicDepartment department = departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(item -> item.getCode().equals("ICO"))
                .findFirst()
                .orElseThrow();
        AcademicSubject subject = subjectRepository
                .findByDepartmentIdAndActiveTrueOrderByNameAsc(department.getId()).stream()
                .filter(item -> item.getCode().equals("ICO-111"))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/api/call-catalogs/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'ICO')]").exists());

        mockMvc.perform(get("/api/call-catalogs/subjects")
                        .param("departmentId", department.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'ICO-111')]").exists());

        LocalDate publicationDate = LocalDate.now();
        String body = """
                {
                  "title": "Convocatoria docente de Marketing",
                  "description": "Convocatoria vinculada al catálogo académico",
                  "requirements": "Título profesional y experiencia",
                  "unit": "valor reemplazado por el catálogo",
                  "publicationDate": "%s",
                  "deadline": "%s",
                  "state": "draft",
                  "callCode": "CAT-%s",
                  "subjectName": "valor reemplazado por el catálogo",
                  "departmentId": %d,
                  "subjectId": %d
                }
                """.formatted(
                publicationDate,
                publicationDate.plusDays(30),
                UUID.randomUUID().toString().substring(0, 8),
                department.getId(),
                subject.getId()
        );

        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentId").value(department.getId()))
                .andExpect(jsonPath("$.subjectId").value(subject.getId()))
                .andExpect(jsonPath("$.unit").value("Ingeniería Comercial"))
                .andExpect(jsonPath("$.subjectCode").value("ICO-111"))
                .andExpect(jsonPath("$.subjectName").value("Fundamentos de Marketing"));
    }

    @Test
    void managesAcademicSubjectsAndRejectsDuplicates() throws Exception {
        AcademicDepartment department = departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(item -> item.getCode().equals("SIS"))
                .findFirst()
                .orElseThrow();
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String code = "TST-" + suffix;
        String createBody = """
                {"departmentId":%d,"code":"%s","name":"Asignatura de prueba %s"}
                """.formatted(department.getId(), code, suffix);

        MvcResult created = mockMvc.perform(post("/api/call-catalogs/subjects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andReturn();
        String subjectId = resourceIdFrom(created);

        mockMvc.perform(post("/api/call-catalogs/subjects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/call-catalogs/subjects/{id}", subjectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"departmentId":%d,"code":"%s","name":"Asignatura actualizada %s"}
                                """.formatted(department.getId(), code, suffix)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asignatura actualizada " + suffix));

        mockMvc.perform(delete("/api/call-catalogs/subjects/{id}", subjectId))
                .andExpect(status().isNoContent());
    }

    @Test
    void createsListsUpdatesAndDeletesPostulation() throws Exception {
        String resumeId = createResume();
        String callId = createCall("open");
        String postulationId = createPostulation(callId, resumeId);

        mockMvc.perform(get("/api/calls/{callId}/postulations", callId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Long.parseLong(postulationId)))
                .andExpect(jsonPath("$[0].candidateName").value("Ana María Pérez López"))
                .andExpect(jsonPath("$[0].resumeVersion").value(1))
                .andExpect(jsonPath("$[0].state").value("received"));

        mockMvc.perform(put("/api/postulations/{id}", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rulesScore": 87.50,
                                  "observations": "Documentación revisada"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rulesScore").value(87.50))
                .andExpect(jsonPath("$.observations").value("Documentación revisada"));

        mockMvc.perform(delete("/api/postulations/{id}", postulationId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateAndPostulationToNonOpenCall() throws Exception {
        String resumeId = createResume();
        String openCallId = createCall("open");
        createPostulation(openCallId, resumeId);

        mockMvc.perform(post("/api/calls/{callId}/postulations", openCallId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postulationJson(resumeId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflicto en el proceso de reclutamiento"));

        String draftCallId = createCall("draft");
        mockMvc.perform(post("/api/calls/{callId}/postulations", draftCallId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postulationJson(resumeId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "La convocatoria " + draftCallId + " debe estar abierta para recibir postulaciones"
                ));
    }

    @Test
    void rejectsSameCandidateWithAnotherResumeVersionInSameCall() throws Exception {
        String candidateId = createCandidate();
        String firstResumeId = createResume(candidateId);
        String secondResumeId = createResume(candidateId);
        String callId = createCall("open");
        createPostulation(callId, firstResumeId);

        mockMvc.perform(post("/api/calls/{callId}/postulations", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postulationJson(secondResumeId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "El candidato " + candidateId
                                + " ya tiene una postulación en la convocatoria " + callId
                ));
    }

    @Test
    void recordsAndReturnsPostulationStateHistory() throws Exception {
        String resumeId = createResume();
        String callId = createCall("open");
        String postulationId = createPostulation(callId, resumeId);

        transition(postulationId, "in_review", "Inicia revisión");
        transition(postulationId, "preselected", "Cumple requisitos");
        transition(postulationId, "in_trio", "Seleccionado para terna");

        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("in_trio"));

        mockMvc.perform(get("/api/postulations/{id}/transitions", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].stateFrom").doesNotExist())
                .andExpect(jsonPath("$[0].stateTo").value("received"))
                .andExpect(jsonPath("$[3].stateFrom").value("preselected"))
                .andExpect(jsonPath("$[3].stateTo").value("in_trio"));
    }

    @Test
    void validatesDatesStatesAndStateTransitions() throws Exception {
        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(callJson("draft", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Solicitud de reclutamiento inválida"));

        mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(callJson("unknown", false)))
                .andExpect(status().isBadRequest());

        String callId = createCall("open");
        mockMvc.perform(put("/api/calls/{id}", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(callJson("draft", false)))
                .andExpect(status().isConflict());

        String postulationId = createPostulation(callId, createResume());
        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state": "approved", "motive": "Intento de salto directo"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state": "rejected"}
                                """))
                .andExpect(status().isBadRequest());

        for (String state : List.of("in_review", "preselected", "in_trio", "approved")) {
            mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"state\":\"" + state + "\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.stateTo").value(state));
        }

        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state": "approved", "motive": "El estado actual no es un cambio"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state": "not_a_state"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportsUnknownResourcesAndProtectsCallWithPostulations() throws Exception {
        mockMvc.perform(get("/api/calls/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/postulations/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());

        String callId = createCall("open");
        createPostulation(callId, createResume());

        mockMvc.perform(delete("/api/calls/{id}", callId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflicto en el proceso de reclutamiento"));
    }

    private String createCandidate() throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MvcResult result = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName": "Pérez",
                                  "secondLastName": "López",
                                  "names": "Ana María",
                                  "documentType": "CI",
                                  "documentNumber": "%s",
                                  "birthdate": "1995-04-12",
                                  "email": "ana.%s@example.com"
                                }
                                """.formatted(documentNumber, documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createResume() throws Exception {
        return createResume(createCandidate());
    }

    private String createResume(String candidateId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/candidates/{candidateId}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "%s",
                                  "place": "La Paz",
                                  "comment": "CV para convocatoria"
                                }
                                """.formatted(LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createCall(String state) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(callJson(state, false)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/calls/\\d+")))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createPostulation(String callId, String resumeId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls/{callId}/postulations", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postulationJson(resumeId)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/postulations/\\d+")))
                .andExpect(jsonPath("$.state").value("received"))
                .andReturn();
        return resourceIdFrom(result);
    }

    private void transition(String postulationId, String state, String motive) throws Exception {
        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state": "%s", "motive": "%s"}
                                """.formatted(state, motive)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stateTo").value(state));
    }

    private String callJson(String state, boolean invalidDates) {
        LocalDate publicationDate = LocalDate.now();
        LocalDate deadline = invalidDates ? publicationDate.minusDays(1) : publicationDate.plusDays(30);
        return """
                {
                  "title": "Docente de Ingeniería de Software",
                  "description": "Convocatoria de prueba",
                  "requirements": "Título profesional y experiencia",
                  "unit": "Departamento de Sistemas",
                  "publicationDate": "%s",
                  "deadline": "%s",
                  "state": "%s"
                }
                """.formatted(publicationDate, deadline, state);
    }

    private String postulationJson(String resumeId) {
        return """
                {
                  "resumeId": %s,
                  "receptionDate": "%s",
                  "observations": "Postulación de prueba"
                }
                """.formatted(resumeId, LocalDate.now());
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
