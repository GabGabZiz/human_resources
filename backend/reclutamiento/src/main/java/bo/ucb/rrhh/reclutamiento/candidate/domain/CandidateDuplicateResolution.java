package bo.ucb.rrhh.reclutamiento.candidate.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum CandidateDuplicateResolution {
    MERGED,
    LINKED,
    SEPARATE;

    @JsonCreator
    public static CandidateDuplicateResolution fromApiValue(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
