package bo.ucb.rrhh.reclutamiento.candidate.api;

import com.jayway.jsonpath.JsonPath;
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

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CandidateDuplicateControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void detectsPossibleDuplicateAfterCreatingCandidate() throws Exception {
        CandidatePair pair = createSimilarCandidates();

        mockMvc.perform(get("/api/candidates/duplicates")
                        .param("candidateId", pair.secondId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].candidateA.id").value(pair.firstId()))
                .andExpect(jsonPath("$[0].candidateB.id").value(pair.secondId()))
                .andExpect(jsonPath("$[0].score").value(greaterThanOrEqualTo(55)))
                .andExpect(jsonPath("$[0].reasons", hasItem("Correo electrónico coincidente")))
                .andExpect(jsonPath("$[0].status").value("pending"));
    }

    @Test
    void recordsSeparatePeopleResolutionAndResponsibleAnalyst() throws Exception {
        CandidatePair pair = createSimilarCandidates();
        Long duplicateId = duplicateIdFor(pair.secondId());

        mockMvc.perform(post("/api/candidates/duplicates/{id}/resolve", duplicateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resolution": "separate",
                                  "resolvedBy": "Analista de pruebas"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("resolved"))
                .andExpect(jsonPath("$.resolution").value("separate"))
                .andExpect(jsonPath("$.resolvedBy").value("Analista de pruebas"))
                .andExpect(jsonPath("$.resolvedAt").exists());

        mockMvc.perform(get("/api/candidates/duplicates")
                        .param("candidateId", pair.secondId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("resolved"))
                .andExpect(jsonPath("$[0].resolution").value("separate"));
    }

    @Test
    void mergesCandidatesWithoutLosingTheirResumes() throws Exception {
        CandidatePair pair = createSimilarCandidates();
        createResume(pair.firstId(), "Perfil principal");
        createResume(pair.secondId(), "Perfil secundario");
        Long duplicateId = duplicateIdFor(pair.secondId());

        mockMvc.perform(post("/api/candidates/duplicates/{id}/resolve", duplicateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resolution": "merged",
                                  "primaryCandidateId": %d,
                                  "resolvedBy": "Analista RR. HH."
                                }
                                """.formatted(pair.firstId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("resolved"))
                .andExpect(jsonPath("$.resolution").value("merged"))
                .andExpect(jsonPath("$.primaryCandidateId").value(pair.firstId()));

        mockMvc.perform(get("/api/candidates/{id}", pair.secondId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.mergedIntoCandidateId").value(pair.firstId()));

        mockMvc.perform(get("/api/candidates/{id}/resumes", pair.firstId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].version", hasItem(1)))
                .andExpect(jsonPath("$[*].version", hasItem(2)));

        mockMvc.perform(get("/api/candidates").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(pair.firstId().intValue())))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(pair.secondId().intValue()))));
    }

    private CandidatePair createSimilarCandidates() throws Exception {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String names = "Prueba" + token;
        String email = "duplicado." + token + "@example.com";
        Long firstId = createCandidate(names, "A" + token, email, "7000" + token.substring(0, 4));
        Long secondId = createCandidate(names, "B" + token, email, "7100" + token.substring(0, 4));
        return new CandidatePair(firstId, secondId);
    }

    private Long createCandidate(String names, String document, String email, String cellphone) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName": "Duplicado",
                                  "secondLastName": "Controlado",
                                  "names": "%s",
                                  "documentType": "CI",
                                  "documentNumber": "%s",
                                  "birthdate": "1990-05-12",
                                  "nationality": "Boliviana",
                                  "cellphone": "%s",
                                  "email": "%s"
                                }
                                """.formatted(names, document, cellphone, email)))
                .andExpect(status().isCreated())
                .andReturn();
        String location = result.getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    private Long duplicateIdFor(Long candidateId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/candidates/duplicates")
                        .param("candidateId", candidateId.toString()))
                .andExpect(status().isOk())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$[0].id");
        return id.longValue();
    }

    private void createResume(Long candidateId, String comment) throws Exception {
        mockMvc.perform(post("/api/candidates/{id}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "%s",
                                  "place": "La Paz",
                                  "comment": "%s"
                                }
                                """.formatted(LocalDate.now(), comment)))
                .andExpect(status().isCreated());
    }

    private record CandidatePair(Long firstId, Long secondId) {
    }
}
