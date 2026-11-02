package bo.ucb.rrhh.reclutamiento.candidate.application;

public class InvalidExperienceDateRangeException extends RuntimeException {

    public InvalidExperienceDateRangeException() {
        super("La fecha final no puede ser anterior a la fecha inicial");
    }
}
