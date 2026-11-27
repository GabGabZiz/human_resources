package bo.ucb.rrhh.reclutamiento.candidate.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.util.UUID;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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

    @Test
    void uploadsSearchesDownloadsAndDeletesPdfResume() throws Exception {
        String candidateId = createCandidate();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "CV Ana María.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\ncontenido de prueba\n%%EOF".getBytes()
        );

        MvcResult created = mockMvc.perform(multipart(
                                "/api/candidates/{candidateId}/resumes/pdf", candidateId
                        )
                        .file(file)
                        .param("date", "2026-10-31")
                        .param("place", "La Paz")
                        .param("comment", "Versión PDF"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("CV Ana María.pdf"))
                .andExpect(jsonPath("$.contentType").value(MediaType.APPLICATION_PDF_VALUE))
                .andExpect(jsonPath("$.fileSize").value(file.getSize()))
                .andExpect(jsonPath("$.contentHash").isNotEmpty())
                .andExpect(jsonPath("$.hasFile").value(true))
                .andReturn();
        String resumeId = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/search")
                        .param("q", "Ana María")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id")
                        .value(org.hamcrest.Matchers.hasItem(Integer.parseInt(resumeId))));

        mockMvc.perform(get("/api/resumes/{id}/file", resumeId))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.startsWith("inline")));

        mockMvc.perform(get("/api/resumes/{id}/file", resumeId).param("download", "true"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.startsWith("attachment")));

        mockMvc.perform(delete("/api/resumes/{id}", resumeId))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectsFilesWhoseContentIsNotPdf() throws Exception {
        String candidateId = createCandidate();
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file",
                "curriculum.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "esto no es un PDF".getBytes()
        );

        mockMvc.perform(multipart("/api/candidates/{candidateId}/resumes/pdf", candidateId)
                        .file(fakePdf)
                        .param("date", "2026-10-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Archivo PDF inválido"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rejectsPdfThatDoesNotUseUcbResumeTemplateWithoutCreatingVersion() throws Exception {
        String candidateId = createCandidate();
        try {
            MockMultipartFile nonUcbPdf = new MockMultipartFile(
                    "file",
                    "curriculum.pdf",
                    MediaType.APPLICATION_PDF_VALUE,
                    "%PDF-1.4\ncontenido sin formulario UCB\n%%EOF".getBytes()
            );

            mockMvc.perform(multipart("/api/candidates/{candidateId}/resumes/import", candidateId)
                            .file(nonUcbPdf)
                            .param("date", "2026-10-31"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.title").value("Formato de hoja de vida no reconocido"));

            mockMvc.perform(get("/api/candidates/{candidateId}/resumes", candidateId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        } finally {
            mockMvc.perform(delete("/api/candidates/{id}", candidateId))
                    .andExpect(status().isNoContent());
        }
    }

    @Test
    void createsCandidateAndResumeFromReviewedExtraction() throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "hoja-vida-revisada.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\ncontenido revisado\n%%EOF".getBytes()
        );
        MockMultipartFile data = new MockMultipartFile(
                "data",
                "reviewed-data.json",
                MediaType.APPLICATION_JSON_VALUE,
                """
                        {
                          "personal": {
                            "firstLastName": "Revisado",
                            "names": "Nombre Confirmado",
                            "documentType": "CI",
                            "documentNumber": "%s",
                            "birthdate": "1992-03-14",
                            "email": "confirmado@example.com"
                          },
                          "academicGrades": [{
                            "title": "Maestría en Gestión",
                            "institution": "Universidad Confirmada",
                            "grade": "Maestría",
                            "date": "2020-06-01"
                          }],
                          "warnings": []
                        }
                        """.formatted(documentNumber).getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/resumes/import/confirmed")
                        .file(file)
                        .file(data)
                        .param("date", "2026-11-10")
                        .param("place", "La Paz"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.candidateName").value("Nombre Confirmado Revisado"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.extractionStatus").value("processed"))
                .andExpect(jsonPath("$.extractedRecords").value(1));
    }

    @Test
    void createsManualCandidateResumeWithoutPdf() throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MockMultipartFile data = new MockMultipartFile(
                "data",
                "manual-data.json",
                MediaType.APPLICATION_JSON_VALUE,
                """
                        {
                          "personal": {
                            "firstLastName": "Manual",
                            "names": "Registro",
                            "documentType": "CI",
                            "documentNumber": "%s",
                            "birthdate": "1990-05-20"
                          },
                          "warnings": []
                        }
                        """.formatted(documentNumber).getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/resumes/manual")
                        .file(data)
                        .param("date", "2026-11-10")
                        .param("comment", "Registro completado manualmente"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.candidateName").value("Registro Manual"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.hasFile").value(false))
                .andExpect(jsonPath("$.extractionStatus").value("processed"))
                .andExpect(jsonPath("$.extractedRecords").value(0));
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
