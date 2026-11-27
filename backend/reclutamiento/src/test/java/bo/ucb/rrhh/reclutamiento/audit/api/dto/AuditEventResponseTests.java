package bo.ucb.rrhh.reclutamiento.audit.api.dto;

import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEvent;
import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEventStatus;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuditEventResponseTests {

    @Test
    void describesLegacyTrioEventsUsingTheirStoredRequestPath() {
        AuditEvent detail = event("/api/trios/42");
        AuditEvent summary = event("/api/trios/42/summary");

        assertEquals("Consultó el detalle de la terna con ID 42", AuditEventResponse.from(detail).action());
        assertEquals("Consultó el resumen de la terna con ID 42", AuditEventResponse.from(summary).action());
    }

    private AuditEvent event(String path) {
        return new AuditEvent(
                OffsetDateTime.now(),
                "auditor.test",
                "Consultó terna",
                "Postulaciones",
                "Terna",
                "42",
                AuditEventStatus.SUCCESS,
                "GET",
                200,
                path,
                null,
                "request-test",
                "127.0.0.***",
                "GET " + path + " finalizó con HTTP 200",
                10
        );
    }
}
