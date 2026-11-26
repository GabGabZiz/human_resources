package bo.ucb.rrhh.reclutamiento.candidate.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CandidateControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsAndRetrievesCandidate() throws Exception {
        String documentNumber = uniqueDocumentNumber();

        MvcResult result = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCandidateJson(documentNumber)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/candidates/\\d+")))
                .andExpect(jsonPath("$.documentType").value("CI"))
                .andExpect(jsonPath("$.documentNumber").value(documentNumber))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andReturn();

        String location = result.getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(get("/api/candidates/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.names").value("Ana María"))
                .andExpect(jsonPath("$.documentNumber").value(documentNumber))
                .andExpect(jsonPath("$.createdAt").exists());

        mockMvc.perform(get("/api/candidates").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].documentNumber", hasItem(documentNumber)));
    }

    @Test
    void rejectsDuplicateDocument() throws Exception {
        String request = validCandidateJson(uniqueDocumentNumber());

        mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Candidato duplicado"));
    }

    @Test
    void rejectsInvalidCandidate() throws Exception {
        mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName": "",
                                  "names": "",
                                  "documentType": "CI",
                                  "documentNumber": "",
                                  "birthdate": "2035-01-01",
                                  "email": "correo-invalido"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Error de validación"))
                .andExpect(jsonPath("$.errorCount").value(5))
                .andExpect(jsonPath("$.errors.firstLastName").exists())
                .andExpect(jsonPath("$.errors.birthdate").exists())
                .andExpect(jsonPath("$.errors.email")
                        .value("El correo electrónico no tiene un formato válido."));
    }

    @Test
    void explainsUnreadableCandidateDate() throws Exception {
        mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName":"Pérez",
                                  "names":"Ana",
                                  "documentType":"CI",
                                  "documentNumber":"%s",
                                  "birthdate":"31/02/2000"
                                }
                                """.formatted(uniqueDocumentNumber())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Formato de solicitud inválido"))
                .andExpect(jsonPath("$.detail").value(
                        "No fue posible interpretar uno o más datos. Revisa especialmente fechas, números y opciones seleccionadas."
                ));
    }

    @Test
    void returnsNotFoundForUnknownCandidate() throws Exception {
        mockMvc.perform(get("/api/candidates/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));
    }

    @Test
    void deletesExistingCandidate() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCandidateJson(uniqueDocumentNumber())))
                .andExpect(status().isCreated())
                .andReturn();

        String location = result.getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(delete("/api/candidates/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/candidates/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsNotFoundWhenDeletingUnknownCandidate() throws Exception {
        mockMvc.perform(delete("/api/candidates/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));
    }

    @Test
    void updatesExistingCandidate() throws Exception {
        String documentNumber = uniqueDocumentNumber();
        MvcResult created = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCandidateJson(documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = candidateIdFrom(created);

        mockMvc.perform(put("/api/candidates/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedCandidateJson(documentNumber)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(Long.parseLong(id)))
                .andExpect(jsonPath("$.firstLastName").value("García"))
                .andExpect(jsonPath("$.names").value("Ana Actualizada"))
                .andExpect(jsonPath("$.documentType").value("CI"))
                .andExpect(jsonPath("$.email").value("ana.actualizada@example.com"));

        mockMvc.perform(get("/api/candidates/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstLastName").value("García"))
                .andExpect(jsonPath("$.cellphone").value("71111111"));
    }

    @Test
    void rejectsDocumentUsedByAnotherCandidateWhenUpdating() throws Exception {
        String firstDocument = uniqueDocumentNumber();
        String secondDocument = uniqueDocumentNumber();

        mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCandidateJson(firstDocument)))
                .andExpect(status().isCreated());

        MvcResult secondCandidate = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCandidateJson(secondDocument)))
                .andExpect(status().isCreated())
                .andReturn();

        mockMvc.perform(put("/api/candidates/{id}", candidateIdFrom(secondCandidate))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedCandidateJson(firstDocument)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Candidato duplicado"));
    }

    @Test
    void returnsNotFoundWhenUpdatingUnknownCandidate() throws Exception {
        mockMvc.perform(put("/api/candidates/{id}", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedCandidateJson(uniqueDocumentNumber())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));
    }

    private String uniqueDocumentNumber() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private String candidateIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private String validCandidateJson(String documentNumber) {
        return """
                {
                  "firstLastName": "Pérez",
                  "secondLastName": "López",
                  "names": "Ana María",
                  "documentType": "ci",
                  "documentNumber": "%s",
                  "documentIssuedIn": "LP",
                  "gender": "F",
                  "maritalStatus": "SOLTERA",
                  "birthdate": "1995-04-12",
                  "birthPlace": "La Paz",
                  "nationality": "Boliviana",
                  "address": "Av. Ejemplo 123",
                  "zone": "Centro",
                  "cellphone": "70000000",
                  "email": "ANA@EXAMPLE.COM"
                }
                """.formatted(documentNumber);
    }

    private String updatedCandidateJson(String documentNumber) {
        return """
                {
                  "firstLastName": "García",
                  "secondLastName": "López",
                  "names": "Ana Actualizada",
                  "documentType": "ci",
                  "documentNumber": "%s",
                  "documentIssuedIn": "LP",
                  "gender": "F",
                  "maritalStatus": "CASADA",
                  "birthdate": "1995-04-12",
                  "birthPlace": "La Paz",
                  "nationality": "Boliviana",
                  "address": "Calle Actualizada 456",
                  "zone": "Sopocachi",
                  "cellphone": "71111111",
                  "email": "ANA.ACTUALIZADA@EXAMPLE.COM"
                }
                """.formatted(documentNumber);
    }
}
