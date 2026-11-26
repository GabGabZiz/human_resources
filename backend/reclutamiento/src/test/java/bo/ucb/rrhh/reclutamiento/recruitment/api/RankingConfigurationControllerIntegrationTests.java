package bo.ucb.rrhh.reclutamiento.recruitment.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RankingConfigurationControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsImmutableAuditableVersions() throws Exception {
        String name = "Ranking auditable " + UUID.randomUUID();
        MvcResult firstResult = mockMvc.perform(post("/api/ranking-configurations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configurationJson(name, 20)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.createdBy").value("Pruebas automatizadas"))
                .andExpect(jsonPath("$.strengthThreshold").value(85.00))
                .andExpect(jsonPath("$.weaknessThreshold").value(55.00))
                .andExpect(jsonPath("$.minimumCompliancePercentage").value(75.00))
                .andExpect(jsonPath("$.criteria.length()").value(8))
                .andReturn();
        Number firstId = JsonPath.read(firstResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/ranking-configurations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configurationJson(name, 25)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.supersedesId").value(firstId.longValue()));

        mockMvc.perform(get("/api/ranking-configurations/{id}", firstId.longValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void rejectsIncompleteOrInvalidWeightDistributions() throws Exception {
        String name = "Ranking inválido " + UUID.randomUUID();
        mockMvc.perform(post("/api/ranking-configurations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configurationJson(name, 30).replace(
                                "\"academic_formation\",\"weight\":15",
                                "\"academic_formation\",\"weight\":20")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("exactamente 100%")));

        mockMvc.perform(post("/api/ranking-configurations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configurationJson(name + " umbrales", 20)
                                .replace("\"weaknessThreshold\": 55", "\"weaknessThreshold\": 90")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        org.hamcrest.Matchers.containsString("debilidad debe ser menor")));
    }

    private String configurationJson(String name, int evaluationWeight) {
        return """
                {
                  "name": "%s",
                  "description": "Reglas usadas para comprobar el historial",
                  "createdBy": "Pruebas automatizadas",
                  "strengthThreshold": 85,
                  "weaknessThreshold": 55,
                  "minimumCompliancePercentage": 75,
                  "criteria": [
                    {"area":"personal_data","weight":10},
                    {"area":"academic_formation","weight":15},
                    {"area":"professional_experience","weight":%d},
                    {"area":"languages","weight":10},
                    {"area":"courses_and_distinctions","weight":10},
                    {"area":"references","weight":10},
                    {"area":"documents","weight":5},
                    {"area":"evaluation_score","weight":%d}
                  ]
                }
                """.formatted(name, 40 - evaluationWeight, evaluationWeight);
    }
}
