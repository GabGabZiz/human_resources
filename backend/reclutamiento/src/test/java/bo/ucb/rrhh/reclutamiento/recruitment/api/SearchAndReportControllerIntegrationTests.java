package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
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
class SearchAndReportControllerIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private CandidateRepository candidateRepository;
    @Autowired private ResumeRepository resumeRepository;
    @Autowired private CallForApplicationRepository callRepository;
    @Autowired private PostulationRepository postulationRepository;

    @Test
    void searchesCandidatesWithFiltersAndPagination() throws Exception {
        String marker = marker();
        createCandidate("Ana " + marker, "Paredes", "CI", marker + "1");
        createCandidate("Bruno " + marker, "Rojas", "PASSPORT", marker + "2");

        mockMvc.perform(get("/api/candidates/search")
                        .param("q", marker)
                        .param("documentType", "ci")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].names").value("Ana " + marker))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mockMvc.perform(get("/api/candidates/search").param("q", marker).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void searchesCallsAndValidatesDateRange() throws Exception {
        String marker = marker();
        String draftId = createCall("Analista " + marker, "draft");
        createCall("Docente " + marker, "open");

        mockMvc.perform(get("/api/calls/search")
                        .param("q", marker)
                        .param("state", "draft"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(Long.parseLong(draftId)));

        mockMvc.perform(get("/api/calls/search")
                        .param("publicationFrom", "2026-12-01")
                        .param("deadlineTo", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Solicitud de reclutamiento inválida"));

        mockMvc.perform(get("/api/calls/search").param("state", "unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchesPostulationsByCallStateCandidateAndScore() throws Exception {
        String marker = marker();
        String callId = createCall("Convocatoria " + marker, "open");
        PostulationData first = createPostulation(callId, "Carla " + marker);
        PostulationData second = createPostulation(callId, "Diego " + marker);
        updatePostulation(first.postulationId(), "85.50");
        updatePostulation(second.postulationId(), "65.00");
        transition(first.postulationId(), "in_review");

        mockMvc.perform(get("/api/postulations/search")
                        .param("callId", callId)
                        .param("state", "in_review")
                        .param("q", "Carla " + marker)
                        .param("minimumScore", "80"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(Long.parseLong(first.postulationId())))
                .andExpect(jsonPath("$.content[0].rulesScore").value(85.50));

        mockMvc.perform(get("/api/postulations/search")
                        .param("minimumScore", "90")
                        .param("maximumScore", "50"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsDashboardTotalsWithoutPersistingTestData() throws Exception {
        long candidatesBefore = candidateRepository.count();
        long resumesBefore = resumeRepository.count();
        long callsBefore = callRepository.count();
        long postulationsBefore = postulationRepository.count();

        String callId = createCall("Dashboard " + marker(), "open");
        createPostulation(callId, "Persona Dashboard");

        mockMvc.perform(get("/api/reports/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCandidates").value(candidatesBefore + 1))
                .andExpect(jsonPath("$.totalResumes").value(resumesBefore + 1))
                .andExpect(jsonPath("$.totalCalls").value(callsBefore + 1))
                .andExpect(jsonPath("$.totalPostulations").value(postulationsBefore + 1))
                .andExpect(jsonPath("$.callsByState.open").isNumber())
                .andExpect(jsonPath("$.postulationsByState.received").isNumber())
                .andExpect(jsonPath("$.totalUsers").value(0));
    }

    @Test
    void reportsCallScoresDocumentsAndCompleteTrios() throws Exception {
        String callId = createCall("Reporte completo " + marker(), "open");
        PostulationData first = createPreselectedPostulation(callId, "Primera Persona", "80.00");
        PostulationData second = createPreselectedPostulation(callId, "Segunda Persona", "90.00");
        PostulationData third = createPreselectedPostulation(callId, "Tercera Persona", "100.00");

        String typeId = createDocumentType();
        createDocument(first.postulationId(), typeId);

        String trioId = createTrio(callId);
        addTrioItem(trioId, first.postulationId(), "80.00");
        addTrioItem(trioId, second.postulationId(), "90.00");
        addTrioItem(trioId, third.postulationId(), "100.00");

        mockMvc.perform(get("/api/reports/calls/{id}", callId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPostulations").value(3))
                .andExpect(jsonPath("$.postulationsByState.in_trio").value(3))
                .andExpect(jsonPath("$.averageRulesScore").value(90.00))
                .andExpect(jsonPath("$.totalDocuments").value(1))
                .andExpect(jsonPath("$.totalTrios").value(1))
                .andExpect(jsonPath("$.completeTrios").value(1));

        mockMvc.perform(get("/api/reports/calls/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    private String createCandidate(String names, String lastName, String documentType, String documentNumber)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName":"%s",
                                  "names":"%s",
                                  "documentType":"%s",
                                  "documentNumber":"%s",
                                  "birthdate":"1993-04-15"
                                }
                                """.formatted(lastName, names, documentType, documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createCall(String title, String state) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"%s",
                                  "description":"Convocatoria para búsqueda y reportes",
                                  "requirements":"Experiencia demostrable",
                                  "unit":"Recursos Humanos",
                                  "publicationDate":"%s",
                                  "deadline":"%s",
                                  "state":"%s"
                                }
                                """.formatted(title, LocalDate.now(), LocalDate.now().plusDays(30), state)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private PostulationData createPostulation(String callId, String candidateName) throws Exception {
        String documentNumber = marker() + marker();
        String candidateId = createCandidate(candidateName, "Busqueda", "CI", documentNumber);
        MvcResult resume = mockMvc.perform(post("/api/candidates/{id}/resumes", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s","place":"La Paz","comment":"CV para reporte"}
                                """.formatted(LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();
        String resumeId = resourceIdFrom(resume);

        MvcResult postulation = mockMvc.perform(post("/api/calls/{id}/postulations", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resumeId":%s,"receptionDate":"%s","source":"Portal web"}
                                """.formatted(resumeId, LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        return new PostulationData(resourceIdFrom(postulation), resumeId, candidateId);
    }

    private PostulationData createPreselectedPostulation(String callId, String name, String score)
            throws Exception {
        PostulationData data = createPostulation(callId, name);
        updatePostulation(data.postulationId(), score);
        transition(data.postulationId(), "in_review");
        transition(data.postulationId(), "preselected");
        return data;
    }

    private void updatePostulation(String postulationId, String score) throws Exception {
        mockMvc.perform(put("/api/postulations/{id}", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"source":"Portal web","rulesScore":%s,"observations":"Evaluada"}
                                """.formatted(score)))
                .andExpect(status().isOk());
    }

    private void transition(String postulationId, String state) throws Exception {
        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state":"%s","motive":"Preparación de reporte"}
                                """.formatted(state)))
                .andExpect(status().isCreated());
    }

    private String createDocumentType() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/document-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Documento de reporte " + marker() + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private void createDocument(String postulationId, String typeId) throws Exception {
        mockMvc.perform(post("/api/postulations/{id}/documents", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "documentTypeId":%s,
                                  "name":"reporte.pdf",
                                  "url":"https://files.example.test/reporte.pdf",
                                  "contentHash":"%s"
                                }
                                """.formatted(typeId, UUID.randomUUID())))
                .andExpect(status().isCreated());
    }

    private String createTrio(String callId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls/{id}/trios", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Terna para reporte\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private void addTrioItem(String trioId, String postulationId, String score) throws Exception {
        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"postulationId":%s,"score":%s,"comment":"Reporte"}
                                """.formatted(postulationId, score)))
                .andExpect(status().isCreated());
    }

    private String marker() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private record PostulationData(String postulationId, String resumeId, String candidateId) {
    }
}
