package bo.ucb.rrhh.reclutamiento.recruitment.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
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
                                  "source": "Portal institucional",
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
                                {"state": "approved", "motive": "Salto inválido"}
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
        MvcResult result = mockMvc.perform(post("/api/candidates/{candidateId}/resumes", createCandidate())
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
                  "source": "Portal web",
                  "observations": "Postulación de prueba"
                }
                """.formatted(resumeId, LocalDate.now());
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
