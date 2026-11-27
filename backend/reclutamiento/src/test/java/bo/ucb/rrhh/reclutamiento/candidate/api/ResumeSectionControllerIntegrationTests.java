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
class ResumeSectionControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesAcademicGrades() throws Exception {
        String resumeId = createResume();
        MvcResult first = mockMvc.perform(post("/api/resumes/{resumeId}/academic-grades", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(academicGradeJson("Licenciatura en Sistemas", "2018-12-10")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resumeId").value(Long.parseLong(resumeId)))
                .andReturn();
        String firstId = resourceIdFrom(first);

        mockMvc.perform(post("/api/resumes/{resumeId}/academic-grades", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(academicGradeJson("Maestría en Ingeniería", "2022-06-15")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/resumes/{resumeId}/academic-grades", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Maestría en Ingeniería"));

        mockMvc.perform(put("/api/academic-grades/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(academicGradeJson("Ingeniería de Sistemas", "2018-12-10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Ingeniería de Sistemas"));

        mockMvc.perform(delete("/api/academic-grades/{id}", firstId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/academic-grades/{id}", firstId))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesLanguageSkills() throws Exception {
        String resumeId = createResume();
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/language-skills", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(languageSkillJson("Inglés", "avanzado", "intermedio", "avanzado")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.readingLevel").value("AVANZADO"))
                .andReturn();
        String languageSkillId = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/language-skills", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].languageName").value("Inglés"));

        mockMvc.perform(put("/api/language-skills/{id}", languageSkillId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(languageSkillJson("Inglés", "nativo", "avanzado", "nativo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.speakingLevel").value("NATIVO"));

        mockMvc.perform(delete("/api/language-skills/{id}", languageSkillId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/language-skills/{id}", languageSkillId))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesSingleCurrentJob() throws Exception {
        String resumeId = createResume();

        mockMvc.perform(post("/api/resumes/{resumeId}/current-job", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(currentJobJson("Universidad Católica Boliviana", "Analista")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resumeId").value(Long.parseLong(resumeId)));

        mockMvc.perform(post("/api/resumes/{resumeId}/current-job", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(currentJobJson("Otra institución", "Consultor")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("El empleo actual ya existe"));

        mockMvc.perform(get("/api/resumes/{resumeId}/current-job", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positionTitle").value("Analista"));

        mockMvc.perform(put("/api/resumes/{resumeId}/current-job", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(currentJobJson("Universidad Católica Boliviana", "Analista Senior")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positionTitle").value("Analista Senior"));

        mockMvc.perform(delete("/api/resumes/{resumeId}/current-job", resumeId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/resumes/{resumeId}/current-job", resumeId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Empleo actual no encontrado"));
    }

    @Test
    void validatesResumeSections() throws Exception {
        String resumeId = createResume();

        mockMvc.perform(post("/api/resumes/{resumeId}/academic-grades", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(academicGradeJson("", "2099-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.graduationDate").exists());

        mockMvc.perform(post("/api/resumes/{resumeId}/language-skills", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(languageSkillJson("", "", "", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.languageName").exists());

        mockMvc.perform(post("/api/resumes/{resumeId}/current-job", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(currentJobJson("", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.employerName").exists());
    }

    @Test
    void returnsNotFoundForUnknownResume() throws Exception {
        mockMvc.perform(post("/api/resumes/{resumeId}/academic-grades", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(academicGradeJson("Licenciatura", "2020-01-01")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/resumes/{resumeId}/language-skills", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(languageSkillJson("Inglés", "ALTO", "ALTO", "ALTO")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/resumes/{resumeId}/current-job", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(currentJobJson("Empresa", "Cargo")))
                .andExpect(status().isNotFound());
    }

    private String createResume() throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MvcResult candidate = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName": "Pérez",
                                  "secondLastName": "López",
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
                                  "comment": "CV para probar sus secciones"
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

    private String academicGradeJson(String title, String graduationDate) {
        return """
                {
                  "title": "%s",
                  "institution": "Universidad Católica Boliviana",
                  "grade": "Licenciatura",
                  "graduationDate": "%s"
                }
                """.formatted(title, graduationDate);
    }

    private String languageSkillJson(
            String language,
            String reading,
            String writing,
            String speaking
    ) {
        return """
                {
                  "languageName": "%s",
                  "readingLevel": "%s",
                  "writingLevel": "%s",
                  "speakingLevel": "%s"
                }
                """.formatted(language, reading, writing, speaking);
    }

    private String currentJobJson(String employer, String position) {
        return """
                {
                  "employerName": "%s",
                  "positionTitle": "%s",
                  "officeTelephone": "2440000",
                  "officeAddress": "Av. 14 de Septiembre",
                  "incorporationDate": "2023-02-01"
                }
                """.formatted(employer, position);
    }
}
