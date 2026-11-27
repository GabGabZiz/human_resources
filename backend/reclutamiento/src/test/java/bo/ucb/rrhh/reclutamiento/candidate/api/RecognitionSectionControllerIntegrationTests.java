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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RecognitionSectionControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesCatalogsAndRejectsDuplicates() throws Exception {
        String marker = marker();
        String publicationTitle = "Artículo científico " + marker;
        String updatedTitle = "Artículo indexado " + marker;
        String publicationTypeId = createCatalog("publication-types", publicationTitle);
        createCatalog("audit-types", "Consultoría " + marker);
        createCatalog("distinction-classes", "Académica " + marker);
        createCatalog("distinction-types", "Premio " + marker);

        mockMvc.perform(get("/api/catalogs/publication-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + publicationTypeId + ")].title")
                        .value(hasItem(publicationTitle)));

        mockMvc.perform(put("/api/catalogs/publication-types/{id}", publicationTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(catalogJson(updatedTitle)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(updatedTitle));

        mockMvc.perform(post("/api/catalogs/publication-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(catalogJson(updatedTitle.toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Entrada de catálogo duplicada"));

        mockMvc.perform(delete("/api/catalogs/publication-types/{id}", publicationTypeId))
                .andExpect(status().isNoContent());
    }

    @Test
    void managesPublications() throws Exception {
        String resumeId = createResume();
        String typeId = createCatalog("publication-types", "Libro");
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/publications", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publicationJson(typeId, "Diseño de sistemas", "2023-05-10")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicationType").value("Libro"))
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/publications", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Diseño de sistemas"));

        mockMvc.perform(put("/api/publications/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publicationJson(typeId, "Diseño de sistemas distribuidos", "2024-02-15")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diseño de sistemas distribuidos"));

        mockMvc.perform(delete("/api/publications/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/publications/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesAuditActivities() throws Exception {
        String resumeId = createResume();
        String auditType = "Consultoría " + marker();
        String typeId = createCatalog("audit-types", auditType);
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/audit-activities", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(auditActivityJson(typeId, "Diagnóstico institucional")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.auditType").value(auditType))
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/audit-activities", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contractingOrganization").value("Fundación Ejemplo"));

        mockMvc.perform(put("/api/audit-activities/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(auditActivityJson(typeId, "Diagnóstico actualizado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diagnóstico actualizado"));

        mockMvc.perform(delete("/api/audit-activities/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void managesDistinctions() throws Exception {
        String resumeId = createResume();
        String classId = createCatalog("distinction-classes", "Académica");
        String typeId = createCatalog("distinction-types", "Premio");
        MvcResult created = mockMvc.perform(post("/api/resumes/{resumeId}/distinctions", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(distinctionJson(classId, typeId, "Universidad Católica Boliviana")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.distinctionClass").value("Académica"))
                .andExpect(jsonPath("$.distinctionType").value("Premio"))
                .andReturn();
        String id = resourceIdFrom(created);

        mockMvc.perform(get("/api/resumes/{resumeId}/distinctions", resumeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].organization").value("Universidad Católica Boliviana"));

        mockMvc.perform(put("/api/distinctions/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(distinctionJson(classId, typeId, "Colegio de Profesionales")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organization").value("Colegio de Profesionales"));

        mockMvc.perform(delete("/api/distinctions/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void validatesReferencesAndDates() throws Exception {
        String resumeId = createResume();

        mockMvc.perform(post("/api/resumes/{resumeId}/publications", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publicationJson(
                                String.valueOf(Long.MAX_VALUE), "Publicación", "2024-01-01"
                        )))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Catálogo no encontrado"));

        String typeId = createCatalog("publication-types", "Ponencia");
        mockMvc.perform(post("/api/resumes/{resumeId}/publications", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publicationJson(typeId, "Publicación futura", "2099-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.publicationDate").exists());

        mockMvc.perform(post("/api/resumes/{resumeId}/distinctions", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(distinctionJson("1", "1", "Organización")))
                .andExpect(status().isNotFound());
    }

    @Test
    void preventsDeletingCatalogEntriesInUse() throws Exception {
        String resumeId = createResume();
        String typeId = createCatalog("publication-types", "Artículo protegido");
        mockMvc.perform(post("/api/resumes/{resumeId}/publications", resumeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publicationJson(typeId, "Publicación protegida", "2024-01-01")))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/catalogs/publication-types/{id}", typeId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Entrada de catálogo en uso"));
    }

    private String createCatalog(String catalog, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/catalogs/{catalog}", catalog)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(catalogJson(title)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String marker() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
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
                                  "comment": "CV para publicaciones y distinciones"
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

    private String catalogJson(String title) {
        return "{\"title\":\"" + title + "\"}";
    }

    private String publicationJson(String typeId, String title, String date) {
        return """
                {
                  "publicationTypeId": %s,
                  "title": "%s",
                  "publicationPlace": "La Paz",
                  "publicationDate": "%s"
                }
                """.formatted(typeId, title, date);
    }

    private String auditActivityJson(String typeId, String title) {
        return """
                {
                  "auditTypeId": %s,
                  "title": "%s",
                  "contractingOrganization": "Fundación Ejemplo",
                  "activityDate": "2024-03-15"
                }
                """.formatted(typeId, title);
    }

    private String distinctionJson(String classId, String typeId, String organization) {
        return """
                {
                  "distinctionClassId": %s,
                  "distinctionTypeId": %s,
                  "organization": "%s",
                  "place": "La Paz",
                  "distinctionDate": "2024-11-20"
                }
                """.formatted(classId, typeId, organization);
    }
}
