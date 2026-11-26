package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateAvailability;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateCandidateRequest(
        @NotBlank @Size(max = 100) String firstLastName,
        @Size(max = 100) String secondLastName,
        @NotBlank @Size(max = 150) String names,
        @Size(max = 100) String marriedLastName,
        @NotBlank @Size(max = 30) String documentType,
        @NotBlank @Size(max = 50) String documentNumber,
        @Size(max = 50) String documentIssuedIn,
        @Size(max = 30) String gender,
        @Size(max = 30) String maritalStatus,
        @NotNull @Past LocalDate birthdate,
        @Size(max = 150) String birthPlace,
        @Size(max = 80) String nationality,
        @Size(max = 255) String address,
        @Size(max = 100) String zone,
        @Size(max = 100) String pensionFund,
        @Size(max = 30) String homeTelephone,
        @Size(max = 30) String cellphone,
        @Email @Size(max = 254) String email,
        CandidateAvailability availability,
        LocalDate availableFrom
) {
}
