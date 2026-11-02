package bo.ucb.rrhh.reclutamiento.recruitment.application;

public class InvalidRecruitmentRequestException extends RuntimeException {
    public InvalidRecruitmentRequestException(String message) {
        super(message);
    }
}
