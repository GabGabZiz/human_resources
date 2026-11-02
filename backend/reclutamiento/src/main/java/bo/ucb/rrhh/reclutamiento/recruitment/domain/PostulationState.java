package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import java.util.Locale;

public enum PostulationState {
    RECEIVED,
    IN_REVIEW,
    OBSERVED,
    PRESELECTED,
    IN_TRIO,
    APPROVED,
    REJECTED,
    CLOSED;

    public static PostulationState from(String value) {
        return PostulationState.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
