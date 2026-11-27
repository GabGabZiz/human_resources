package bo.ucb.rrhh.reclutamiento.candidate.application;

public class AcademicGradeNotFoundException extends RuntimeException {

    public AcademicGradeNotFoundException(Long id) {
        super("No se encontró el grado académico con id " + id);
    }
}
