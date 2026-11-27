package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicClassificationStatus;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicGrade;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateAvailability;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.ProfessionalExperience;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AcademicGradeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ProfessionalExperienceRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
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
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TrioControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired private PostulationRepository postulationRepository;
    @Autowired private CandidateRepository candidateRepository;
    @Autowired private AcademicGradeRepository academicGradeRepository;
    @Autowired private ProfessionalExperienceRepository professionalExperienceRepository;

    @Test
    void keepsAllEvaluatedCandidatesWithoutExplorationFilters() throws Exception {
        String callId = createCall("open");
        String matchingId = createPreselectedPostulation(callId);
        String diplomaId = createPreselectedPostulation(callId);
        String unavailableId = createPreselectedPostulation(callId);

        Postulation matching = postulationRepository.findDetailedById(Long.valueOf(matchingId)).orElseThrow();
        Postulation diploma = postulationRepository.findDetailedById(Long.valueOf(diplomaId)).orElseThrow();
        Postulation unavailable = postulationRepository.findDetailedById(Long.valueOf(unavailableId)).orElseThrow();

        matching.getResume().getCandidate().setAvailability(CandidateAvailability.IMMEDIATE);
        diploma.getResume().getCandidate().setAvailability(CandidateAvailability.FIFTEEN_DAYS);
        unavailable.getResume().getCandidate().setAvailability(CandidateAvailability.THIRTY_DAYS);
        candidateRepository.saveAll(List.of(
                matching.getResume().getCandidate(), diploma.getResume().getCandidate(),
                unavailable.getResume().getCandidate()
        ));

        AcademicGrade master = academicGrade(matching, "Maestría en Gestión", AcademicLevel.MASTER, EducationType.FORMAL_DEGREE);
        AcademicGrade matchingDiploma = academicGrade(matching, "Diplomado en Gestión", null, EducationType.DIPLOMA);
        AcademicGrade matchingSeminar = academicGrade(matching, "Seminario de Selección", null, EducationType.SEMINAR);
        AcademicGrade diplomaGrade = academicGrade(diploma, "Diplomado en Gestión", null, EducationType.DIPLOMA);
        academicGradeRepository.saveAll(List.of(master, matchingDiploma, matchingSeminar, diplomaGrade));

        ProfessionalExperience experience = new ProfessionalExperience();
        experience.setResume(matching.getResume());
        experience.setWorkPlace("Universidad Católica Boliviana");
        experience.setPositionTitle("Analista senior");
        experience.setStartDate(LocalDate.now().minusYears(6));
        professionalExperienceRepository.save(experience);

        mockMvc.perform(post("/api/calls/{id}/trios/preview", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(previewJson(List.of(matchingId, diplomaId, unavailableId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].postulationId").value(Long.parseLong(matchingId)))
                .andExpect(jsonPath("$[0].requirementCompliancePercentage").isNumber())
                .andExpect(jsonPath("$[0].profileCompletionPercentage").isNumber())
                .andExpect(jsonPath("$[0].highestAcademicLevel").value("master"))
                .andExpect(jsonPath("$[0].experienceYears").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5.9)))
                .andExpect(jsonPath("$[0].availability").value("immediate"));

        mockMvc.perform(post("/api/calls/{id}/trios/preview", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(complementaryPreviewJson(List.of(matchingId, diplomaId, unavailableId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].postulationId").value(Long.parseLong(matchingId)))
                .andExpect(jsonPath("$[0].educationTypes", org.hamcrest.Matchers.hasItems("diploma", "seminar")));
    }

    @Test
    void exportsTrioAsPdf() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);

        mockMvc.perform(get("/api/trios/{id}/pdf", trioId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"terna-" + trioId + ".pdf\""))
                .andExpect(result -> assertTrue(result.getResponse().getContentAsByteArray().length > 1_000));
    }

    @Test
    void managesEmptyTrio() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);

        mockMvc.perform(get("/api/trios/{id}", trioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callId").value(Long.parseLong(callId)))
                .andExpect(jsonPath("$.memberCount").value(0))
                .andExpect(jsonPath("$.complete").value(false));

        mockMvc.perform(put("/api/trios/{id}", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Terna actualizada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments").value("Terna actualizada"));

        mockMvc.perform(get("/api/calls/{id}/trios", callId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Long.parseLong(trioId)));

        mockMvc.perform(delete("/api/trios/{id}", trioId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/trios/{id}", trioId))
                .andExpect(status().isNotFound());
    }

    @Test
    void buildsCompleteTrioAndUpdatesPostulationStates() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String first = createPreselectedPostulation(callId);
        String second = createPreselectedPostulation(callId);
        String third = createPreselectedPostulation(callId);

        addItem(trioId, first);
        addItem(trioId, second);
        addItem(trioId, third);

        mockMvc.perform(get("/api/trios/{id}", trioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.complete").value(true))
                .andExpect(jsonPath("$.criteria.length()").value(0))
                .andExpect(jsonPath("$.items[0].postulationId").value(Long.parseLong(first)))
                .andExpect(jsonPath("$.items[0].score").value(100.00))
                .andExpect(jsonPath("$.items[0].requirementCompliancePercentage").value(100.00))
                .andExpect(jsonPath("$.items[0].profileCompletionPercentage").isNumber())
                .andExpect(jsonPath("$.items[0].criterionResults.length()").value(0))
                .andExpect(jsonPath("$.items[2].postulationId").value(Long.parseLong(third)));

        mockMvc.perform(get("/api/postulations/{id}", first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("in_trio"));

        mockMvc.perform(get("/api/postulations/{id}/transitions", first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[3].stateFrom").value("preselected"))
                .andExpect(jsonPath("$[3].stateTo").value("in_trio"));
    }

    @Test
    void rejectsDuplicateAndFourthMember() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String first = createPreselectedPostulation(callId);
        String second = createPreselectedPostulation(callId);
        String third = createPreselectedPostulation(callId);
        String fourth = createPreselectedPostulation(callId);

        addItem(trioId, first);
        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(first)))
                .andExpect(status().isConflict());

        addItem(trioId, second);
        addItem(trioId, third);
        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(fourth)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La terna " + trioId + " ya tiene tres integrantes"));
    }

    @Test
    void validatesCallAndPostulationEligibility() throws Exception {
        String draftCallId = createCall("draft");
        mockMvc.perform(post("/api/calls/{id}/trios", draftCallId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"No permitida\"}"))
                .andExpect(status().isConflict());

        String firstCallId = createCall("open");
        String secondCallId = createCall("open");
        String trioId = createTrio(firstCallId);
        String wrongCallPostulation = createPreselectedPostulation(secondCallId);
        String receivedPostulation = createPostulation(firstCallId);
        String unevaluatedPostulation = createPreselectedWithoutEvaluation(firstCallId);

        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(wrongCallPostulation)))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(receivedPostulation)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "La postulación " + receivedPostulation
                                + " debe estar preselected o in_trio para incorporarse a una terna"
                ));

        mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(unevaluatedPostulation)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "La postulación " + unevaluatedPostulation
                                + " debe tener una evaluación completada para incorporarse a una terna"
                ));
    }

    @Test
    void updatesAndRemovesMemberRestoringPreselectedState() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String postulationId = createPreselectedPostulation(callId);
        String itemId = addItem(trioId, postulationId);

        mockMvc.perform(put("/api/trio-items/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"comment":"Justificación actualizada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100.00))
                .andExpect(jsonPath("$.comment").value("Justificación actualizada"));

        mockMvc.perform(delete("/api/trio-items/{id}", itemId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("preselected"));

        mockMvc.perform(get("/api/postulations/{id}/transitions", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[4].stateFrom").value("in_trio"))
                .andExpect(jsonPath("$[4].stateTo").value("preselected"));

        mockMvc.perform(get("/api/trio-items/{id}", itemId))
                .andExpect(status().isNotFound());
    }

    @Test
    void keepsInTrioUntilLastMembershipIsRemoved() throws Exception {
        String callId = createCall("open");
        String firstTrioId = createTrio(callId);
        String secondTrioId = createTrio(callId);
        String postulationId = createPreselectedPostulation(callId);

        addItem(firstTrioId, postulationId);
        addItem(secondTrioId, postulationId);

        mockMvc.perform(delete("/api/trios/{id}", firstTrioId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("in_trio"));

        mockMvc.perform(delete("/api/trios/{id}", secondTrioId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/postulations/{id}", postulationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("preselected"));
    }

    @Test
    void createsRequirementBasedTrioAtomically() throws Exception {
        String callId = createCall("open");
        String first = createPreselectedPostulation(callId);
        String second = createPreselectedPostulation(callId);
        String third = createPreselectedPostulation(callId);

        MvcResult created = mockMvc.perform(post("/api/calls/{id}/trios", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requirementTrioJson(first, second, third)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Terna por requisitos"))
                .andExpect(jsonPath("$.status").value("submitted"))
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.criteria.length()").value(0))
                .andExpect(jsonPath("$.items[0].comment").value("Mayor experiencia relevante"))
                .andExpect(jsonPath("$.items[0].requirementCompliancePercentage").isNumber())
                .andExpect(jsonPath("$.items[0].profileCompletionPercentage").isNumber())
                .andExpect(jsonPath("$.items[0].criterionResults.length()").value(0))
                .andReturn();

        mockMvc.perform(get("/api/trios/{id}/summary", resourceIdFrom(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.minimumCompliancePercentage").value(70.00))
                .andExpect(jsonPath("$.members.length()").value(3))
                .andExpect(jsonPath("$.averageCompliance").isNumber())
                .andExpect(jsonPath("$.strengths").isArray())
                .andExpect(jsonPath("$.weaknesses").isArray())
                .andExpect(jsonPath("$.narrative").value(
                        org.hamcrest.Matchers.containsString("cumplimiento promedio")));
    }

    @Test
    void rejectsTrioMemberWithoutJustification() throws Exception {
        String callId = createCall("open");
        String first = createPreselectedPostulation(callId);
        String second = createPreselectedPostulation(callId);
        String third = createPreselectedPostulation(callId);
        String payload = requirementTrioJson(first, second, third)
                .replace("Mayor experiencia relevante", "   ");

        mockMvc.perform(post("/api/calls/{id}/trios", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresAtLeastThreeCompletedEvaluations() throws Exception {
        String callId = createCall("open");
        String first = createPreselectedWithoutEvaluation(callId);
        String second = createPreselectedWithoutEvaluation(callId);
        createPreselectedWithoutEvaluation(callId);
        completeEvaluation(first, 80);
        completeEvaluation(second, 75);

        mockMvc.perform(post("/api/calls/{id}/trios", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"No permitida todavía\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Se necesitan al menos tres postulaciones preseleccionadas con evaluación completada "
                                + "para crear una terna. Evaluaciones disponibles: 2"
                ));
    }

    @Test
    void keepsRequirementComplianceIndependentFromEvaluationScore() throws Exception {
        String callId = createCall("open");
        String trioId = createTrio(callId);
        String postulationId = createPreselectedPostulation(callId);
        String itemId = addItem(trioId, postulationId);

        completeEvaluation(postulationId, 100);

        mockMvc.perform(get("/api/trio-items/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100.00))
                .andExpect(jsonPath("$.requirementCompliancePercentage").value(100.00))
                .andExpect(jsonPath("$.profileCompletionPercentage").isNumber())
                .andExpect(jsonPath("$.criterionResults.length()").value(0));
    }

    private String createCall(String state) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Convocatoria para ternas",
                                  "description": "Prueba de generación de ternas",
                                  "requirements": "Cumplir el perfil requerido",
                                  "unit": "Recursos Humanos",
                                  "publicationDate": "%s",
                                  "deadline": "%s",
                                  "state": "%s"
                                }
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(30), state)))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createTrio(String callId) throws Exception {
        createPreselectedPostulation(callId);
        createPreselectedPostulation(callId);
        createPreselectedPostulation(callId);
        MvcResult result = mockMvc.perform(post("/api/calls/{id}/trios", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Terna de prueba\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", org.hamcrest.Matchers.matchesPattern("/api/trios/\\d+")
                ))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String createPreselectedPostulation(String callId) throws Exception {
        String postulationId = createPreselectedWithoutEvaluation(callId);
        completeEvaluation(postulationId, 80);
        return postulationId;
    }

    private String createPreselectedWithoutEvaluation(String callId) throws Exception {
        String postulationId = createPostulation(callId);
        transition(postulationId, "in_review");
        transition(postulationId, "preselected");
        return postulationId;
    }

    private void completeEvaluation(String postulationId, int score) throws Exception {
        mockMvc.perform(put("/api/evaluations/{id}", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scores":{
                                    "experience":%d,
                                    "education":%d,
                                    "technical":%d,
                                    "interview":%d
                                  },
                                  "comment":"Evaluación para terna",
                                  "evaluator":"Pruebas de integración",
                                  "status":"completed"
                                }
                                """.formatted(score, score, score, score)))
                .andExpect(status().isOk());
    }

    private String createPostulation(String callId) throws Exception {
        String documentNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MvcResult candidate = mockMvc.perform(post("/api/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstLastName":"Rojas",
                                  "secondLastName":"Vargas",
                                  "names":"Alex",
                                  "documentType":"CI",
                                  "documentNumber":"%s",
                                  "birthdate":"1993-04-15"
                                }
                                """.formatted(documentNumber)))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult resume = mockMvc.perform(post("/api/candidates/{id}/resumes", resourceIdFrom(candidate))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s","place":"La Paz","comment":"CV para terna"}
                                """.formatted(LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult postulation = mockMvc.perform(post("/api/calls/{id}/postulations", callId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resumeId":%s,
                                 "receptionDate":"%s"
                                }
                                """.formatted(resourceIdFrom(resume), LocalDate.now())))
                .andExpect(status().isCreated())
                .andReturn();
        return resourceIdFrom(postulation);
    }

    private void transition(String postulationId, String state) throws Exception {
        mockMvc.perform(post("/api/postulations/{id}/transitions", postulationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"state":"%s","motive":"Preparación de terna"}
                                """.formatted(state)))
                .andExpect(status().isCreated());
    }

    private String addItem(String trioId, String postulationId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/trios/{id}/items", trioId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(postulationId)))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", org.hamcrest.Matchers.matchesPattern("/api/trio-items/\\d+")
                ))
                .andReturn();
        return resourceIdFrom(result);
    }

    private String itemJson(String postulationId) {
        return """
                {
                  "postulationId": %s,
                  "comment": "Evaluación para la terna"
                }
                """.formatted(postulationId);
    }

    private String requirementTrioJson(String first, String second, String third) {
        return """
                {
                  "name": "Terna por requisitos",
                  "comments": "Selección por cumplimiento de requisitos",
                  "status": "submitted",
                  "createdBy": "Pruebas",
                  "members": [
                    {"postulationId":%s,"justification":"Mayor experiencia relevante"},
                    {"postulationId":%s,"justification":"Formación alineada al cargo"},
                    {"postulationId":%s,"justification":"Perfil integral para la convocatoria"}
                  ]
                }
                """.formatted(first, second, third);
    }

    private AcademicGrade academicGrade(
            Postulation postulation,
            String title,
            AcademicLevel level,
            EducationType type
    ) {
        AcademicGrade grade = new AcademicGrade();
        grade.setResume(postulation.getResume());
        grade.setTitle(title);
        grade.setInstitution("Universidad de prueba");
        grade.setGrade(title);
        grade.setGraduationDate(LocalDate.now().minusYears(2));
        grade.setAcademicLevel(level);
        grade.setEducationType(type);
        grade.setClassificationStatus(AcademicClassificationStatus.CONFIRMED);
        grade.setClassificationConfidence(java.math.BigDecimal.ONE);
        return grade;
    }

    private String previewJson(List<String> postulationIds) {
        return """
                {
                  "postulationIds":[%s]
                }
                """.formatted(String.join(",", postulationIds));
    }

    private String complementaryPreviewJson(List<String> postulationIds) {
        return """
                {
                  "postulationIds":[%s]
                }
                """.formatted(String.join(",", postulationIds));
    }

    private String resourceIdFrom(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
