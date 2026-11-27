package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicClassificationStatus;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AcademicClassificationService {

    public Classification classify(String title, String grade) {
        String value = normalize((title == null ? "" : title) + " " + (grade == null ? "" : grade));

        // La formación complementaria se evalúa primero: un "Diplomado en..." no es una maestría
        // aunque su nombre incluya esa palabra.
        if (contains(value, "diplomado", "diploma")) return inferred(null, EducationType.DIPLOMA, "0.96");
        if (contains(value, "especialidad", "especializacion")) return inferred(null, EducationType.SPECIALIZATION, "0.94");
        if (contains(value, "certificacion", "certificado")) return inferred(null, EducationType.CERTIFICATION, "0.91");
        if (contains(value, "seminario")) return inferred(null, EducationType.SEMINAR, "0.92");
        if (contains(value, "curso", "taller")) return inferred(null, EducationType.COURSE, "0.88");

        if (contains(value, "doctorado", "doctor of", "phd", "ph.d")) return formal(AcademicLevel.DOCTORATE, "0.97");
        if (contains(value, "maestria", "master", "mba", "msc", "m.sc")) return formal(AcademicLevel.MASTER, "0.96");
        if (contains(value, "licenciatura", "licenciado", "licenciada", "ingenieria", "ingeniero", "ingeniera", "arquitectura")) return formal(AcademicLevel.BACHELOR, "0.93");
        if (contains(value, "tecnico superior", "tecnica superior")) return formal(AcademicLevel.TECHNICAL_HIGHER, "0.94");
        if (contains(value, "tecnico medio", "tecnica media")) return formal(AcademicLevel.TECHNICAL_MIDDLE, "0.94");
        if (contains(value, "bachiller")) return formal(AcademicLevel.SECONDARY, "0.90");

        return new Classification(null, EducationType.OTHER,
                AcademicClassificationStatus.PENDING_REVIEW, BigDecimal.ZERO);
    }

    private Classification formal(AcademicLevel level, String confidence) {
        return inferred(level, EducationType.FORMAL_DEGREE, confidence);
    }

    private Classification inferred(AcademicLevel level, EducationType type, String confidence) {
        return new Classification(level, type, AcademicClassificationStatus.INFERRED, new BigDecimal(confidence));
    }

    private boolean contains(String value, String... terms) {
        for (String term : terms) {
            if (Pattern.compile("(^|\\s)" + Pattern.quote(term) + "($|\\s)")
                    .matcher(value).find()) return true;
        }
        return false;
    }

    private String normalize(String value) {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9.]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public record Classification(
            AcademicLevel academicLevel,
            EducationType educationType,
            AcademicClassificationStatus status,
            BigDecimal confidence
    ) {
    }
}
