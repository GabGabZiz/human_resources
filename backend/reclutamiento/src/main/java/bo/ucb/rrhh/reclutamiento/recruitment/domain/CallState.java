package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import java.util.Locale;

public enum CallState {
    DRAFT,
    OPEN,
    CLOSED;

    public static CallState from(String value) {
        return CallState.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
