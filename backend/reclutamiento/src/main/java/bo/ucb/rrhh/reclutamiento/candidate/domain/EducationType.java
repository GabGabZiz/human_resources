package bo.ucb.rrhh.reclutamiento.candidate.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum EducationType {
    FORMAL_DEGREE,
    DIPLOMA,
    SPECIALIZATION,
    COURSE,
    CERTIFICATION,
    SEMINAR,
    OTHER;

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static EducationType fromApiValue(String value) {
        return value == null || value.isBlank() ? null : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
