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
class RecruitmentMetadataControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesDocumentTypes() throws Exception {
        String typeId = createDocumentType("Hoja de vida");

        mockMvc.perform(get("/api/document-types/{id}", typeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hoja de vida"));

        mockMvc.perform(put("/api/document-types/{id}", typeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Curriculum vitae\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Curriculum vitae"));

        mockMvc.perform(get("/api/document-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + typeId + ")]").exists());

        mockMvc.perform(delete("/api/document-types/{id}", typeId))
                .andExpect(status().isNoContent());
    }

    @Test
    void createsListsUpdatesAndDeletesDocuments() throws Exception {
        String postulationId = createPostulation();
        String typeId = createDocumentType("Certificado de trabajo");
        String documentId = createDocument(postulationId, typeId, uniqueHash());

        mockMvc.perform(get("/api/postulations/{id}/documents", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Long.parseLong(documentId)))
                .andExpect(jsonPath("$[0].documentTypeTitle").value("Certificado de trabajo"));

        String updatedHash = uniqueHash();
        mockMvc.perform(put("/api/documents/{id}", documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(documentJson(typeId, updatedHash, "certificado-actualizado.pdf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("certificado-actualizado.pdf"))
                .andExpect(jsonPath("$.contentHash").value(updatedHash));

        mockMvc.perform(delete("/api/documents/{id}", documentId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/documents/{id}", documentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateDocumentHashAndProtectsUsedType() throws Exception {
        String postulationId = createPostulation();
        String typeId = createDocumentType("Titulo profesional");
        String contentHash = uniqueHash();
        createDocument(postulationId, typeId, contentHash);

        mockMvc.perform(post("/api/postulations/{id}/documents", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(documentJson(typeId, contentHash, "copia.pdf")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflicto en el proceso de reclutamiento"));

        mockMvc.perform(delete("/api/document-types/{id}", typeId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "El tipo documental " + typeId + " está siendo utilizado por al menos un documento"
                ));
    }

    @Test
    void managesAndValidatesTags() throws Exception {
        String tagId = createTag("Prioridad alta", "#c1121f");

        mockMvc.perform(get("/api/tags/{id}", tagId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.colorHex").value("#C1121F"));

        mockMvc.perform(put("/api/tags/{id}", tagId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("Entrevista", "#003049")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Entrevista"));

        mockMvc.perform(post("/api/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("entrevista", "#669BBC")))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("Color inválido", "rojo")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.colorHex").exists());

        mockMvc.perform(delete("/api/tags/{id}", tagId))
                .andExpect(status().isNoContent());
    }

    @Test
    void assignsListsAndUnassignsTag() throws Exception {
        String postulationId = createPostulation();
        String tagId = createTag("Documentacion completa", "#2A9D8F");

        mockMvc.perform(post("/api/postulations/{postulationId}/tags/{tagId}", postulationId, tagId))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "/api/postulations/" + postulationId + "/tags/" + tagId
                ))
                .andExpect(jsonPath("$.name").value("Documentacion completa"));

        mockMvc.perform(get("/api/postulations/{id}/tags", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tagId").value(Long.parseLong(tagId)));

        mockMvc.perform(post("/api/postulations/{postulationId}/tags/{tagId}", postulationId, tagId))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/postulations/{postulationId}/tags/{tagId}", postulationId, tagId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/postulations/{id}/tags", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deletingTagAlsoRemovesItsAssignments() throws Exception {
        String postulationId = createPostulation();
        String tagId = createTag("Temporal", "#457B9D");
        mockMvc.perform(post("/api/postulations/{postulationId}/tags/{tagId}", postulationId, tagId))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/tags/{id}", tagId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/postulations/{id}/tags", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void reportsUnknownMetadataResources() throws Exception {
        mockMvc.perform(get("/api/document-types/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/documents/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tags/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/postulations/{id}/documents", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/postulations/{id}/tags", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    private String createPostulation() throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MvcResult candidate = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName": "Vargas",
                                  "secondLastName": "Rojas",
                                  "names": "Carla",
                                  "documentType": "CI",
                                  "documentNumber": "%s",
                                  "birthdate": "1994-04-15"
                                }
                                """.formatted(documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult resume = mockMvc.perform(post("/api/candidates/{id}/resumes", resourceIdFrom(candidate))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s", "place":"La Paz", "comment":"CV de prueba"}
                                """.formatted(LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult call = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Convocatoria de metadatos",
                                  "description": "Prueba de documentos y etiquetas",
                                  "requirements": "Documentación respaldatoria",
                                  "unit": "Recursos Humanos",
                                  "publicationDate": "%s",
                                  "deadline": "%s",
                                  "state": "open"
                                }
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(30))))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult postulation = mockMvc.perform(post("/api/calls/{id}/postulations", resourceIdFrom(call))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resumeId": %s,
                                  "receptionDate": "%s",
                                  "source": "Portal web"
                                }
                                """.formatted(resourceIdFrom(resume), LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(postulation);
    }

    private String createDocumentType(String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/document-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"%s\"}".formatted(title)))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", org.hamcrest.Matchers.matchesPattern("/api/document-types/\\d+")
                ))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createDocument(String postulationId, String typeId, String contentHash) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/postulations/{id}/documents", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(documentJson(typeId, contentHash, "certificado.pdf")))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createTag(String name, String colorHex) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(name, colorHex)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String documentJson(String typeId, String contentHash, String name) {
        return """
                {
                  "documentTypeId": %s,
                  "name": "%s",
                  "url": "https://files.example.test/%s",
                  "contentHash": "%s"
                }
                """.formatted(typeId, name, name, contentHash);
    }

    private String tagJson(String name, String colorHex) {
        return """
                {
                  "name": "%s",
                  "description": "Etiqueta creada durante las pruebas",
                  "colorHex": "%s"
                }
                """.formatted(name, colorHex);
    }

    private String uniqueHash() {
        return UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
