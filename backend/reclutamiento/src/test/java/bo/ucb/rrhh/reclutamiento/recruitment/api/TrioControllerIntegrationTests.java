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
class TrioControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesEmptyTrio() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);

        mockMvc.perform(get("/api/trios/{id}", trioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callId").value(Long.parseLong(callId)))
                .andExpect(jsonPath("$.memberCount").value(0))
                .andExpect(jsonPath("$.complete").value(false));

        mockMvc.perform(put("/api/trios/{id}", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Terna actualizada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments").value("Terna actualizada"));

        mockMvc.perform(get("/api/calls/{id}/trios", callId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Long.parseLong(trioId)));

        mockMvc.perform(delete("/api/trios/{id}", trioId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/trios/{id}", trioId))
                .andExpect(status().isNotFound());
    }

    @Test
    void buildsCompleteTrioAndUpdatesPostulationStates() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String first = createPreselectedPostulation(callId);
        String second = createPreselectedPostulation(callId);
        String third = createPreselectedPostulation(callId);

        addItem(trioId, first, "81.25");
        addItem(trioId, second, "92.50");
        addItem(trioId, third, "88.00");

        mockMvc.perform(get("/api/trios/{id}", trioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.complete").value(true))
                .andExpect(jsonPath("$.items[0].postulationId").value(Long.parseLong(second)))
                .andExpect(jsonPath("$.items[0].score").value(92.50))
                .andExpect(jsonPath("$.items[2].postulationId").value(Long.parseLong(first)));

        mockMvc.perform(get("/api/postulations/{id}", first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("in_trio"));

        mockMvc.perform(get("/api/postulations/{id}/transitions", first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[3].stateFrom").value("preselected"))
                .andExpect(jsonPath("$[3].stateTo").value("in_trio"));
    }

    @Test
    void rejectsDuplicateAndFourthMember() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String first = createPreselectedPostulation(callId);
        String second = createPreselectedPostulation(callId);
        String third = createPreselectedPostulation(callId);
        String fourth = createPreselectedPostulation(callId);

        addItem(trioId, first, "90.00");
        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(first, "90.00")))
                .andExpect(status().isConflict());

        addItem(trioId, second, "85.00");
        addItem(trioId, third, "80.00");
        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(fourth, "75.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La terna " + trioId + " ya tiene tres integrantes"));
    }

    @Test
    void validatesCallAndPostulationEligibility() throws Exception {
        String draftCallId = createCall("draft");
        mockMvc.perform(post("/api/calls/{id}/trios", draftCallId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"No permitida\"}"))
                .andExpect(status().isConflict());

        String firstCallId = createCall("open");
        String secondCallId = createCall("open");
        String trioId = createTrio(firstCallId);
        String wrongCallPostulation = createPreselectedPostulation(secondCallId);
        String receivedPostulation = createPostulation(firstCallId);

        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(wrongCallPostulation, "80.00")))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(receivedPostulation, "80.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "La postulación " + receivedPostulation
                                + " debe estar preselected o in_trio para incorporarse a una terna"
                ));
    }

    @Test
    void updatesAndRemovesMemberRestoringPreselectedState() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String postulationId = createPreselectedPostulation(callId);
        String itemId = addItem(trioId, postulationId, "70.00");

        mockMvc.perform(put("/api/trio-items/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"score":95.75,"comment":"Puntaje actualizado"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(95.75))
                .andExpect(jsonPath("$.comment").value("Puntaje actualizado"));

        mockMvc.perform(delete("/api/trio-items/{id}", itemId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("preselected"));

        mockMvc.perform(get("/api/postulations/{id}/transitions", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[4].stateFrom").value("in_trio"))
                .andExpect(jsonPath("$[4].stateTo").value("preselected"));

        mockMvc.perform(get("/api/trio-items/{id}", itemId))
                .andExpect(status().isNotFound());
    }

    @Test
    void keepsInTrioUntilLastMembershipIsRemoved() throws Exception {
        String callId = createCall("open");
        String firstTrioId = createTrio(callId);
        String secondTrioId = createTrio(callId);
        String postulationId = createPreselectedPostulation(callId);

        addItem(firstTrioId, postulationId, "90.00");
        addItem(secondTrioId, postulationId, "91.00");

        mockMvc.perform(delete("/api/trios/{id}", firstTrioId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("in_trio"));

        mockMvc.perform(delete("/api/trios/{id}", secondTrioId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("preselected"));
    }

    private String createCall(String state) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Convocatoria para ternas",
                                  "description": "Prueba de generación de ternas",
                                  "requirements": "Cumplir el perfil requerido",
                                  "unit": "Recursos Humanos",
                                  "publicationDate": "%s",
                                  "deadline": "%s",
                                  "state": "%s"
                                }
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(30), state)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createTrio(String callId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls/{id}/trios", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Terna de prueba\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", org.hamcrest.Matchers.matchesPattern("/api/trios/\\d+")
                ))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createPreselectedPostulation(String callId) throws Exception {
        String postulationId = createPostulation(callId);
        transition(postulationId, "in_review");
        transition(postulationId, "preselected");
        return postulationId;
    }

    private String createPostulation(String callId) throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MvcResult candidate = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName":"Rojas",
                                  "secondLastName":"Vargas",
                                  "names":"Alex",
                                  "documentType":"CI",
                                  "documentNumber":"%s",
                                  "birthdate":"1993-04-15"
                                }
                                """.formatted(documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult resume = mockMvc.perform(post("/api/candidates/{id}/resumes", resourceIdFrom(candidate))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s","place":"La Paz","comment":"CV para terna"}
                                """.formatted(LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult postulation = mockMvc.perform(post("/api/calls/{id}/postulations", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resumeId":%s,
                                  "receptionDate":"%s",
                                  "source":"Portal web"
                                }
                                """.formatted(resourceIdFrom(resume), LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(postulation);
    }

    private void transition(String postulationId, String state) throws Exception {
        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state":"%s","motive":"Preparación de terna"}
                                """.formatted(state)))
                .andExpect(status().isCreated());
    }

    private String addItem(String trioId, String postulationId, String score) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(postulationId, score)))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", org.hamcrest.Matchers.matchesPattern("/api/trio-items/\\d+")
                ))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String itemJson(String postulationId, String score) {
        return """
                {
                  "postulationId": %s,
                  "score": %s,
                  "comment": "Evaluación para la terna"
                }
                """.formatted(postulationId, score);
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
