package ke.go.socialassistance.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;
import java.util.List;

/**
 * Drafts may be incomplete. Mandatory-field rules are enforced when the draft is submitted.
 */
public record ApplicationRequest(
        @Size(max = 80) String firstName,
        @Size(max = 80) String middleName,
        @Size(max = 80) String lastName,
        @Pattern(regexp = "[A-Za-z0-9]{1,20}") String idNumber,
        LocalDate applicationDate,
        LocalDate applicantSignedDate,
        LocalDate dateOfBirth,
        @Size(max = 255) String postalAddress,
        @Size(max = 255) String physicalAddress,
        List<@NotBlank @Size(max = 30) String> telephoneContacts,
        String sexCode,
        String maritalStatusCode,
        Integer villageId,
        Set<@NotNull Integer> programmeIds
) {
}
