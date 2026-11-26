package bo.ucb.rrhh.reclutamiento.candidate.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum AcademicLevel {
    SECONDARY(1),
    TECHNICAL_MIDDLE(2),
    TECHNICAL_HIGHER(3),
    BACHELOR(4),
    MASTER(5),
    DOCTORATE(6);

    private final int rank;

    AcademicLevel(int rank) {
        this.rank = rank;
    }

    public boolean isAtLeast(AcademicLevel minimum) {
        return rank >= minimum.rank;
    }

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static AcademicLevel fromApiValue(String value) {
        return value == null || value.isBlank() ? null : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
