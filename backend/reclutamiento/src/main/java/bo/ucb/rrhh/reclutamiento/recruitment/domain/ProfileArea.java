package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum ProfileArea {
    PERSONAL_DATA("Datos personales"),
    ACADEMIC_FORMATION("Formación académica"),
    LANGUAGES("Idiomas"),
    PROFESSIONAL_EXPERIENCE("Experiencia profesional"),
    COURSES_AND_DISTINCTIONS("Cursos y distinciones"),
    REFERENCES("Referencias"),
    DOCUMENTS("Documentos"),
    EVALUATION_SCORE("Puntaje de evaluación");

    private final String label;

    ProfileArea(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @JsonCreator
    public static ProfileArea fromApiValue(String value) {
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    @JsonValue
    public String apiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
