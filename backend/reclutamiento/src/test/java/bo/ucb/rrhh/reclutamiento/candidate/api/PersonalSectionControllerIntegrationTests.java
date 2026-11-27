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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PersonalSectionControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesAffiliations() throws Exception {
        String resumeId = createResume();
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/affiliations", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(affiliationJson("Colegio de Ingenieros", "Miembro", "2020-05-10")))
                .andExpect(status().isCreated())
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(post("/api/resumes/{resumeId}/affiliations", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(affiliationJson("Sociedad Científica", "Asociado", "2024-01-15")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/resumes/{resumeId}/affiliations", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].institution").value("Sociedad Científica"));

        mockMvc.perform(put("/api/affiliations/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(affiliationJson("Colegio de Ingenieros", "Miembro titular", "2020-05-10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.condition").value("Miembro titular"));

        mockMvc.perform(delete("/api/affiliations/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/affiliations/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesWorkReferences() throws Exception {
        String resumeId = createResume();
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/work-references", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workReferenceJson("María Pérez", "MARIA@EXAMPLE.COM")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("maria@example.com"))
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/work-references", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("María Pérez"));

        mockMvc.perform(put("/api/work-references/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workReferenceJson("María Elena Pérez", "maria.elena@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("María Elena Pérez"));

        mockMvc.perform(delete("/api/work-references/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/work-references/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesRelativeDeclarations() throws Exception {
        String resumeId = createResume();
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/relative-declarations", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(relativeJson("Carlos Pérez", 2018)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/relative-declarations", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entryYear").value(2018));

        mockMvc.perform(put("/api/relative-declarations/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(relativeJson("Carlos Alberto Pérez", 2019)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entryYear").value(2019));

        mockMvc.perform(delete("/api/relative-declarations/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/relative-declarations/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesPersonalSections() throws Exception {
        String resumeId = createResume();

        mockMvc.perform(post("/api/resumes/{resumeId}/affiliations", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(affiliationJson("", "", "2099-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.institution").exists())
                .andExpect(jsonPath("$.errors.date").exists());

        mockMvc.perform(post("/api/resumes/{resumeId}/work-references", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workReferenceJson("", "correo-invalido")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists());

        mockMvc.perform(post("/api/resumes/{resumeId}/relative-declarations", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(relativeJson("Familiar", 1800)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.entryYear").exists());
    }

    @Test
    void returnsNotFoundForUnknownResume() throws Exception {
        mockMvc.perform(post("/api/resumes/{resumeId}/affiliations", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(affiliationJson("Institución", "Miembro", "2020-01-01")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/resumes/{resumeId}/work-references", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workReferenceJson("Referencia", "ref@example.com")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/resumes/{resumeId}/relative-declarations", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(relativeJson("Familiar", 2020)))
                .andExpect(status().isNotFound());
    }

    private String createResume() throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MvcResult candidate = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName": "Pérez",
                                  "names": "Ana María",
                                  "documentType": "CI",
                                  "documentNumber": "%s",
                                  "birthdate": "1995-04-12"
                                }
                                """.formatted(documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        String candidateId = resourceIdFrom(candidate);
        MvcResult resume = mockMvc.perform(post("/api/candidates/{candidateId}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "2025-01-10",
                                  "place": "La Paz",
                                  "comment": "CV para afiliaciones y referencias"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(resume);
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private String affiliationJson(String institution, String condition, String date) {
        return """
                {
                  "institution": "%s",
                  "condition": "%s",
                  "date": "%s"
                }
                """.formatted(institution, condition, date);
    }

    private String workReferenceJson(String name, String email) {
        return """
                {
                  "fullName": "%s",
                  "positionTitle": "Gerente de Tecnología",
                  "institution": "Empresa Ejemplo",
                  "employmentRelationship": "Supervisor directo",
                  "phone": "70000001",
                  "email": "%s"
                }
                """.formatted(name, email);
    }

    private String relativeJson(String name, int year) {
        return """
                {
                  "fullName": "%s",
                  "positionTitle": "Analista",
                  "entryYear": %d
                }
                """.formatted(name, year);
    }
}
