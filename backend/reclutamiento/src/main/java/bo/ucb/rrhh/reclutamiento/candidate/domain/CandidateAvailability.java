package bo.ucb.rrhh.reclutamiento.candidate.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum CandidateAvailability {
    IMMEDIATE(0),
    FIFTEEN_DAYS(15),
    THIRTY_DAYS(30),
    NOT_SPECIFIED(Integer.MAX_VALUE);

    private final int days;

    CandidateAvailability(int days) {
        this.days = days;
    }

    public boolean isWithin(CandidateAvailability maximum) {
        return days <= maximum.days;
    }

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static CandidateAvailability fromApiValue(String value) {
        return value == null || value.isBlank() ? null : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
