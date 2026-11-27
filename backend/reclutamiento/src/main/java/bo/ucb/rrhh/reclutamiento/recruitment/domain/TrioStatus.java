package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum TrioStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    OBSERVED;

    @JsonCreator
    public static TrioStatus fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
