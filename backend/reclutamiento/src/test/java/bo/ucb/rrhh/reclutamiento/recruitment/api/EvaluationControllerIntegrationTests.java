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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EvaluationControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsEvaluablePostulationsAsDrafts() throws Exception {
        String callId = createCall();
        String postulationId = createEvaluablePostulation(callId);

        mockMvc.perform(get("/api/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criteria.length()").value(4))
                .andExpect(jsonPath("$.criteria[0].id").value("experience"))
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + postulationId + ")].status")
                        .value("draft"))
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + postulationId + ")].totalScore")
                        .value(0.00))
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + postulationId + ")].completionPercentage")
                        .value(5.00))
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + postulationId + ")].requirementCompliancePercentage")
                        .value(100.00))
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + postulationId + ")].mandatoryRequirementsMet")
                        .value(true));
    }

    @Test
    void calculatesWeightedScoreAndRanksCompletedEvaluationsPerCall() throws Exception {
        String callId = createCall();
        String first = createEvaluablePostulation(callId);
        String second = createEvaluablePostulation(callId);

        update(first, 80, 90, 85, 75, "completed")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalScore").value(83.25))
                .andExpect(jsonPath("$.rank").value(1))
                .andExpect(jsonPath("$.evaluator").value("Evaluadora de prueba"));

        update(second, 50, 50, 50, 50, "completed")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalScore").value(50.00))
                .andExpect(jsonPath("$.rank").value(2));

        mockMvc.perform(get("/api/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + first + ")].rank").value(1))
                .andExpect(jsonPath("$.evaluations[?(@.postulationId == " + second + ")].rank").value(2));

        mockMvc.perform(get("/api/postulations/{id}", first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rulesScore").value(83.25));
    }

    @Test
    void rejectsIncompleteCriterionSet() throws Exception {
        String postulationId = createEvaluablePostulation(createCall());

        mockMvc.perform(put("/api/evaluations/{id}", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scores":{"experience":80,"education":90},
                                  "comment":"Faltan criterios",
                                  "evaluator":"Evaluadora de prueba",
                                  "status":"completed"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "Debes registrar una calificación para cada criterio de evaluación"
                ));
    }

    private org.springframework.test.web.servlet.ResultActions update(
            String postulationId,
            int experience,
            int education,
            int technical,
            int interview,
            String evaluationStatus
    ) throws Exception {
        return mockMvc.perform(put("/api/evaluations/{id}", postulationId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "scores":{
                            "experience":%d,
                            "education":%d,
                            "technical":%d,
                            "interview":%d
                          },
                          "comment":"Evaluación integral",
                          "evaluator":"Evaluadora de prueba",
                          "status":"%s"
                        }
                        """.formatted(experience, education, technical, interview, evaluationStatus)));
    }

    private String createCall() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Convocatoria para evaluar",
                                  "description":"Prueba de evaluación y ranking",
                                  "requirements":"Cumplir el perfil requerido",
                                  "unit":"Recursos Humanos",
                                  "publicationDate":"%s",
                                  "deadline":"%s",
                                  "state":"open"
                                }
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(30))))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createEvaluablePostulation(String callId) throws Exception {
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
                                {"date":"%s","place":"La Paz","comment":"CV para evaluación"}
                                """.formatted(LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult postulation = mockMvc.perform(post("/api/calls/{id}/postulations", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resumeId":%s,"receptionDate":"%s"}
                                """.formatted(resourceIdFrom(resume), LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        String postulationId = resourceIdFrom(postulation);

        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state":"in_review","motive":"Inicio de evaluación"}
                                """))
                .andExpect(status().isCreated());
        return postulationId;
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
