package bo.ucb.rrhh.reclutamiento.audit.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TransactionAuditFilterTests {

    private final TransactionAuditFilter filter = new TransactionAuditFilter(null);

    @Test
    void attributesTheSuccessfulLoginToTheAuthenticatedUser() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(AuditRequestAttributes.AUTHENTICATED_USERNAME, "  superadmin  ");

        assertEquals("superadmin", filter.username(request));
    }

    @Test
    void distinguishesTheTrioQueriesPerformedWhenOpeningTheReviewScreen() {
        assertEquals(
                "Consultó el detalle de la terna con ID 12",
                filter.action("GET", "/api/trios/12", "Terna")
        );
        assertEquals(
                "Consultó el resumen de la terna con ID 12",
                filter.action("GET", "/api/trios/12/summary", "Terna")
        );
    }

    @Test
    void distinguishesTheTrioListAndObservations() {
        assertEquals(
                "Consultó el listado de ternas",
                filter.action("GET", "/api/trios", "Terna")
        );
        assertEquals(
                "Consultó las observaciones de la terna con ID 12",
                filter.action("GET", "/api/trios/12/observations", "Terna")
        );
    }

    @Test
    void classifiesEveryRecruitmentModuleUsedByTheApplication() {
        assertAll(
                () -> assertResource("/api/calls", "Convocatorias", "Convocatoria"),
                () -> assertResource("/api/call-catalogs/departments", "Asignaturas", "Carrera"),
                () -> assertResource("/api/call-catalogs/subjects", "Asignaturas", "Asignatura"),
                () -> assertResource("/api/candidates/12", "Candidatos", "Candidato"),
                () -> assertResource("/api/resumes/8", "Hojas de vida", "Hoja de vida"),
                () -> assertResource("/api/academic-grades/4", "Hojas de vida", "Formación académica"),
                () -> assertResource("/api/postulations/6", "Postulaciones", "Postulación"),
                () -> assertResource("/api/documents/9", "Postulaciones", "Documento adjunto"),
                () -> assertResource("/api/postulations/6/documents", "Postulaciones", "Documento adjunto"),
                () -> assertResource("/api/evaluations/6", "Evaluaciones", "Evaluación"),
                () -> assertResource("/api/ranking-configurations", "Evaluaciones", "Configuración de ponderación"),
                () -> assertResource("/api/trios/3", "Ternas", "Terna"),
                () -> assertResource("/api/trios/3/items", "Ternas", "Integrante de terna"),
                () -> assertResource("/api/trio-items/7", "Ternas", "Integrante de terna"),
                () -> assertResource("/api/reports/dashboard", "Dashboard", "Reporte de reclutamiento"),
                () -> assertResource("/api/catalogs/languages", "Catálogos", "Catálogo de hoja de vida"),
                () -> assertResource("/api/users/2", "Control de acceso", "Usuario"),
                () -> assertResource("/api/audit-events", "Auditoría", "Evento de auditoría")
        );
    }

    @Test
    void describesTheMainBusinessActionsInsteadOfGenericUpdates() {
        assertAll(
                () -> assertEquals("Evaluó la postulación con ID 12", filter.action("PUT", "/api/evaluations/12", "Evaluación")),
                () -> assertEquals("Creó una configuración de ponderación", filter.action("POST", "/api/ranking-configurations", "Configuración de ponderación")),
                () -> assertEquals("Agregó una observación a la terna con ID 12", filter.action("POST", "/api/trios/12/observations", "Terna")),
                () -> assertEquals("Asignó la etiqueta con ID 4 a la postulación con ID 12", filter.action("POST", "/api/postulations/12/tags/4", "Etiqueta")),
                () -> assertEquals("Quitó la etiqueta con ID 4 de la postulación con ID 12", filter.action("DELETE", "/api/postulations/12/tags/4", "Etiqueta")),
                () -> assertEquals("Consultó el dashboard de reclutamiento", filter.action("GET", "/api/reports/dashboard/summary", "Reporte de reclutamiento")),
                () -> assertEquals("Consultó el listado de asignaturas", filter.action("GET", "/api/call-catalogs/subjects", "Asignatura"))
        );
    }

    @Test
    void includesIdentifiersAndDistinguishesListsFromDetails() {
        assertAll(
                () -> assertEquals("Consultó el listado de candidatos", filter.action("GET", "/api/candidates", "Candidato")),
                () -> assertEquals("Consultó el listado filtrado de candidatos", filter.action("GET", "/api/candidates/search", "Candidato")),
                () -> assertEquals("Consultó candidato con ID 25", filter.action("GET", "/api/candidates/25", "Candidato")),
                () -> assertEquals("Actualizó candidato con ID 25", filter.action("PUT", "/api/candidates/25", "Candidato")),
                () -> assertEquals("Eliminó candidato con ID 25", filter.action("DELETE", "/api/candidates/25", "Candidato")),
                () -> assertEquals("Consultó las hojas de vida del candidato con ID 25", filter.action("GET", "/api/candidates/25/resumes", "Hoja de vida")),
                () -> assertEquals("Consultó el listado de registros de formación académica de la hoja de vida con ID 9", filter.action("GET", "/api/resumes/9/academic-grades", "Formación académica"))
        );
    }

    @Test
    void describesNestedCreationUsingParentAndCreatedIdentifiers() {
        assertAll(
                () -> assertEquals(
                        "Creó postulación con ID 77 para la convocatoria con ID 5",
                        filter.action("POST", "/api/calls/5/postulations", "Postulación", "77", 201)
                ),
                () -> assertEquals(
                        "Creó formación académica con ID 18 en la hoja de vida con ID 9",
                        filter.action("POST", "/api/resumes/9/academic-grades", "Formación académica", "18", 201)
                ),
                () -> assertEquals(
                        "Agregó integrante con ID 31 a la terna con ID 6",
                        filter.action("POST", "/api/trios/6/items", "Integrante de terna", "31", 201)
                )
        );
    }

    @Test
    void describesFailedActionsAsAttempts() {
        assertAll(
                () -> assertEquals("Validó la sesión activa", filter.action("GET", "/api/auth/me", "Sesión", null, 200)),
                () -> assertEquals("Intentó iniciar sesión sin éxito", filter.action("POST", "/api/auth/login", "Sesión", null, 401)),
                () -> assertEquals("Intentó eliminar candidato con ID 25", filter.action("DELETE", "/api/candidates/25", "Candidato", "25", 409)),
                () -> assertEquals("Intentó importar una hoja de vida mediante OCR", filter.action("POST", "/api/resumes/ocr/confirmed", "Hoja de vida", null, 400))
        );
    }

    private void assertResource(String path, String module, String entity) {
        TransactionAuditFilter.Resource resource = filter.resource(path);
        assertEquals(module, resource.module());
        assertEquals(entity, resource.entity());
    }
}
