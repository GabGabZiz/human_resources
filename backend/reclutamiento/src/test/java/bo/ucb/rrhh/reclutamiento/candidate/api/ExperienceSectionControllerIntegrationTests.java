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
class ExperienceSectionControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesProfessionalExperiences() throws Exception {
        String resumeId = createResume();
        MvcResult first = mockMvc.perform(post("/api/resumes/{resumeId}/professional-experiences", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(professionalExperienceJson(
                                "Empresa Inicial",
                                "Desarrollador",
                                "2018-01-01",
                                "2020-12-31"
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        String firstId = resourceIdFrom(first);

        mockMvc.perform(post("/api/resumes/{resumeId}/professional-experiences", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(professionalExperienceJson(
                                "Empresa Actual",
                                "Analista",
                                "2022-01-01",
                                null
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endDate").doesNotExist());

        mockMvc.perform(get("/api/resumes/{resumeId}/professional-experiences", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].workPlace").value("Empresa Actual"));

        mockMvc.perform(put("/api/professional-experiences/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(professionalExperienceJson(
                                "Empresa Inicial Actualizada",
                                "Desarrollador Senior",
                                "2018-01-01",
                                "2021-06-30"
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positionTitle").value("Desarrollador Senior"));

        mockMvc.perform(delete("/api/professional-experiences/{id}", firstId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/professional-experiences/{id}", firstId))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesTeachingExperiences() throws Exception {
        String resumeId = createResume();
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/teaching-experiences", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(teachingExperienceJson("Programación I", "2020-02-01", "2022-12-15")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.university").value("Universidad Católica Boliviana"))
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/teaching-experiences", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subject").value("Programación I"));

        mockMvc.perform(put("/api/teaching-experiences/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(teachingExperienceJson("Programación II", "2020-02-01", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("Programación II"));

        mockMvc.perform(delete("/api/teaching-experiences/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/teaching-experiences/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesCoursesTaught() throws Exception {
        String resumeId = createResume();
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/courses-taught", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Arquitectura de Software")))
                .andExpect(status().isCreated())
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(post("/api/resumes/{resumeId}/courses-taught", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Bases de Datos")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/resumes/{resumeId}/courses-taught", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Arquitectura de Software"))
                .andExpect(jsonPath("$[1].title").value("Bases de Datos"));

        mockMvc.perform(put("/api/courses-taught/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Arquitectura Empresarial")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Arquitectura Empresarial"));

        mockMvc.perform(delete("/api/courses-taught/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/courses-taught/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidExperienceDateRanges() throws Exception {
        String resumeId = createResume();

        mockMvc.perform(post("/api/resumes/{resumeId}/professional-experiences", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(professionalExperienceJson(
                                "Empresa",
                                "Cargo",
                                "2024-01-01",
                                "2023-12-31"
                        )))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Rango de fechas inválido"));

        mockMvc.perform(post("/api/resumes/{resumeId}/teaching-experiences", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(teachingExperienceJson("Materia", "2024-01-01", "2023-12-31")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Rango de fechas inválido"));

        mockMvc.perform(post("/api/resumes/{resumeId}/professional-experiences", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(professionalExperienceJson(
                                "Empresa",
                                "Cargo",
                                "2099-01-01",
                                null
                        )))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.startDate").exists());
    }

    @Test
    void returnsNotFoundForUnknownResume() throws Exception {
        mockMvc.perform(post("/api/resumes/{resumeId}/professional-experiences", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(professionalExperienceJson("Empresa", "Cargo", "2020-01-01", null)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/resumes/{resumeId}/teaching-experiences", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(teachingExperienceJson("Materia", "2020-01-01", null)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/resumes/{resumeId}/courses-taught", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Curso")))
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
                                  "comment": "CV para probar experiencia"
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

    private String professionalExperienceJson(
            String workPlace,
            String position,
            String startDate,
            String endDate
    ) {
        String endDateJson = endDate == null ? "null" : "\"" + endDate + "\"";
        return """
                {
                  "professionalStartDate": "2015-01-01",
                  "workPlace": "%s",
                  "positionTitle": "%s",
                  "startDate": "%s",
                  "endDate": %s
                }
                """.formatted(workPlace, position, startDate, endDateJson);
    }

    private String teachingExperienceJson(String subject, String startDate, String endDate) {
        String endDateJson = endDate == null ? "null" : "\"" + endDate + "\"";
        return """
                {
                  "teachingStartDate": "2018-01-01",
                  "ucbTeachingStartDate": "2020-02-01",
                  "subject": "%s",
                  "university": "Universidad Católica Boliviana",
                  "startDate": "%s",
                  "endDate": %s
                }
                """.formatted(subject, startDate, endDateJson);
    }

    private String courseJson(String title) {
        return """
                {
                  "title": "%s",
                  "institution": "Universidad Católica Boliviana",
                  "city": "La Paz",
                  "country": "Bolivia"
                }
                """.formatted(title);
    }
}
