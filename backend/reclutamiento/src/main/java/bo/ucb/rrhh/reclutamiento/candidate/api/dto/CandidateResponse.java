package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateAvailability;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record CandidateResponse(
        Long id,
        String firstLastName,
        String secondLastName,
        String names,
        String marriedLastName,
        String documentType,
        String documentNumber,
        String documentIssuedIn,
        String gender,
        String maritalStatus,
        LocalDate birthdate,
        String birthPlace,
        String nationality,
        String address,
        String zone,
        String pensionFund,
        String homeTelephone,
        String cellphone,
        String email,
        CandidateAvailability availability,
        LocalDate availableFrom,
        OffsetDateTime createdAt,
        boolean active,
        Long mergedIntoCandidateId
) {
}
