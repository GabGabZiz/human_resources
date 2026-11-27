package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum EvaluationStatus {
    DRAFT,
    COMPLETED;

    @JsonCreator
    public static EvaluationStatus fromApiValue(String value) {
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
