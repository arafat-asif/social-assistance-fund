package ke.go.socialassistance.dto;

import ke.go.socialassistance.domain.SocialApplication;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record ApplicationResponse(Integer id, long version, String firstName, String middleName, String lastName,
                                  String idNumber, LocalDate applicationDate, LocalDate applicantSignedDate,
                                  LocalDate dateOfBirth,
                                  String postalAddress, String physicalAddress, List<String> telephoneContacts,
                                  String sexCode, String maritalStatusCode,
                                  Integer villageId, String villageName, String status,
                                  Set<ProgrammeSummary> programmes, String creatorUsername,
                                  String officerName, String officerDesignation, String officerSignatureReference,
                                  LocalDate officerSignedDate,
                                  String decisionReason, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
    public record ProgrammeSummary(Integer id, String code, String name) {
    }

    public static ApplicationResponse from(SocialApplication a) {
        return new ApplicationResponse(a.getId(), a.getVersion(), a.getFirstName(), a.getMiddleName(), a.getLastName(), a.getIdNumber(),
                a.getApplicationDate(), a.getApplicantSignedDate(), a.getDateOfBirth(), a.getPostalAddress(), a.getPhysicalAddress(),
                List.copyOf(a.getTelephoneContacts()), a.getSexCode(), a.getMaritalStatusCode(), a.getVillage() == null ? null : a.getVillage().getId(),
                a.getVillage() == null ? null : a.getVillage().getName(), a.getStatus().name(),
                a.getProgrammes().stream().map(p -> new ProgrammeSummary(p.getId(), p.getCode(), p.getName())).collect(Collectors.toSet()),
                a.getCreatorUsername(), a.getOfficerName(), a.getOfficerDesignation(), a.getOfficerSignatureReference(), a.getOfficerSignedDate(),
                a.getDecisionReason(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
