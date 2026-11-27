package bo.ucb.rrhh.reclutamiento.audit.api;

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
import java.time.ZoneId;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuditEventControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void recordsSuccessfulTransactionsAndExposesTheirDetail() throws Exception {
        String requestId = "audit-test-" + UUID.randomUUID();

        mockMvc.perform(get("/api/candidates/search")
                        .header("X-Request-Id", requestId)
                        .header("X-Audit-User", "auditor.test"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", requestId));

        String today = LocalDate.now(ZoneId.of("America/La_Paz")).toString();
        MvcResult result = mockMvc.perform(get("/api/audit-events")
                        .param("search", requestId)
                        .param("module", "candidatos")
                        .param("status", "success")
                        .param("from", today)
                        .param("to", today))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.logs[0].user").value("auditor.test"))
                .andExpect(jsonPath("$.logs[0].module").value("Candidatos"))
                .andExpect(jsonPath("$.logs[0].action").value("Consultó el listado filtrado de candidatos"))
                .andExpect(jsonPath("$.logs[0].status").value("success"))
                .andExpect(jsonPath("$.logs[0].requestId").value(requestId))
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.logs[0].id");
        mockMvc.perform(get("/api/audit-events/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value(requestId))
                .andExpect(jsonPath("$.context").value(org.hamcrest.Matchers.containsString("HTTP 200")));
    }

    @Test
    void recordsRejectedTransactionsAsWarnings() throws Exception {
        String requestId = "audit-warning-" + UUID.randomUUID();

        mockMvc.perform(post("/api/candidates")
                        .header("X-Request-Id", requestId)
                        .header("X-Audit-User", "auditor.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/audit-events")
                        .param("search", requestId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logs[0].status").value("warning"))
                .andExpect(jsonPath("$.logs[0].action").value("Intentó crear candidato"))
                .andExpect(jsonPath("$.logs[0].context").value(org.hamcrest.Matchers.containsString("HTTP 400")));
    }

    @Test
    void rejectsAnInvalidDateRange() throws Exception {
        mockMvc.perform(get("/api/audit-events")
                        .param("from", "2026-11-17")
                        .param("to", "2026-11-16"))
                .andExpect(status().isBadRequest());
    }
}
