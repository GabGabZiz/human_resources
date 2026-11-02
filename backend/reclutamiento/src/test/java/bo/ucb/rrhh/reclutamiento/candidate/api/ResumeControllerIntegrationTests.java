package bo.ucb.rrhh.reclutamiento.candidate.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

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
class ResumeControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsSequentialVersionsAndListsNewestFirst() throws Exception {
        String candidateId = createCandidate();

        mockMvc.perform(post("/api/candidates/{candidateId}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2025-01-10", "Primera versión")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/resumes/\\d+")))
                .andExpect(jsonPath("$.candidateId").value(Long.parseLong(candidateId)))
                .andExpect(jsonPath("$.candidateName").value("Ana María Pérez López"))
                .andExpect(jsonPath("$.version").value(1));

        mockMvc.perform(post("/api/candidates/{candidateId}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2025-06-15", "Segunda versión")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(get("/api/candidates/{candidateId}/resumes", candidateId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].version").value(2))
                .andExpect(jsonPath("$[1].version").value(1));
    }

    @Test
    void getsUpdatesAndDeletesResume() throws Exception {
        String candidateId = createCandidate();
        MvcResult created = mockMvc.perform(post("/api/candidates/{candidateId}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2025-01-10", "Versión inicial")))
                .andExpect(status().isCreated())
                .andReturn();
        String resumeId = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{id}", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        mockMvc.perform(put("/api/resumes/{id}", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2025-08-20", "Comentario actualizado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.date").value("2025-08-20"))
                .andExpect(jsonPath("$.comment").value("Comentario actualizado"));

        mockMvc.perform(delete("/api/resumes/{id}", resumeId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/resumes/{id}", resumeId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Currículum no encontrado"));
    }

    @Test
    void rejectsInvalidResume() throws Exception {
        String candidateId = createCandidate();

        mockMvc.perform(post("/api/candidates/{candidateId}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2099-01-01", "Fecha futura")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Error de validación"))
                .andExpect(jsonPath("$.errors.date").exists());
    }

    @Test
    void returnsNotFoundForUnknownCandidate() throws Exception {
        mockMvc.perform(post("/api/candidates/{candidateId}/resumes", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2025-01-10", "CV inexistente")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));

        mockMvc.perform(get("/api/candidates/{candidateId}/resumes", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsNotFoundForUnknownResume() throws Exception {
        mockMvc.perform(get("/api/resumes/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/resumes/{id}", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resumeJson("2025-01-10", "CV inexistente")))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/resumes/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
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

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private String resumeJson(String date, String comment) {
        return """
                {
                  "date": "%s",
                  "place": "La Paz",
                  "comment": "%s"
                }
                """.formatted(date, comment);
    }
}
