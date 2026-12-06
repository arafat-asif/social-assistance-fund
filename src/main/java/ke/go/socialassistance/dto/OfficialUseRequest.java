package ke.go.socialassistance.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record OfficialUseRequest(@NotBlank @Size(max = 120) String officerName,
                                 @NotBlank @Size(max = 120) String designation,
                                 @NotBlank @Size(max = 150) String signatureReference,
                                 @NotNull LocalDate signedDate) {
}
