package ke.go.socialassistance.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "social_applications", indexes = {
        @Index(name = "ix_application_status_date", columnList = "status,application_date"),
        @Index(name = "ix_application_name", columnList = "last_name,first_name")
})
public class SocialApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Version
    private long version;
    @Column(name = "first_name", length = 80)
    private String firstName;
    @Column(name = "middle_name", length = 80)
    private String middleName;
    @Column(name = "last_name", length = 80)
    private String lastName;
    @Column(name = "id_number", unique = true, length = 20)
    private String idNumber;
    @Column(name = "application_date")
    private LocalDate applicationDate;
    @Column(name = "applicant_signed_date")
    private LocalDate applicantSignedDate;
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;
    @Column(name = "postal_address", length = 255)
    private String postalAddress;
    @Column(name = "physical_address", length = 255)
    private String physicalAddress;
    @ElementCollection
    @CollectionTable(name = "application_telephone_contacts", joinColumns = @JoinColumn(name = "application_id"))
    @OrderColumn(name = "contact_order")
    @Column(name = "telephone_number", nullable = false, length = 30)
    private List<String> telephoneContacts = new ArrayList<>();
    @Column(name = "sex_code", length = 20)
    private String sexCode;
    @Column(name = "marital_status_code", length = 30)
    private String maritalStatusCode;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "village_id")
    private Village village;
    @ManyToMany
    @JoinTable(name = "application_programmes", joinColumns = @JoinColumn(name = "application_id"), inverseJoinColumns = @JoinColumn(name = "programme_id"))
    private Set<Programme> programmes = new LinkedHashSet<>();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ApplicationStatus status = ApplicationStatus.DRAFT;
    @Column(name = "creator_username", nullable = false, length = 100)
    private String creatorUsername;
    @Column(name = "officer_name", length = 120)
    private String officerName;
    @Column(name = "officer_designation", length = 120)
    private String officerDesignation;
    @Column(name = "officer_signature_reference", length = 150)
    private String officerSignatureReference;
    @Column(name = "officer_signed_date")
    private LocalDate officerSignedDate;
    @Column(name = "decision_reason", length = 1000)
    private String decisionReason;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public SocialApplication() {
    }

    public Integer getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getCreatorUsername() {
        return creatorUsername;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getIdNumber() {
        return idNumber;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public List<String> getTelephoneContacts() {
        return telephoneContacts;
    }

    public Village getVillage() {
        return village;
    }

    public LocalDate getApplicantSignedDate() {
        return applicantSignedDate;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getPostalAddress() {
        return postalAddress;
    }

    public String getPhysicalAddress() {
        return physicalAddress;
    }

    public String getSexCode() {
        return sexCode;
    }

    public String getMaritalStatusCode() {
        return maritalStatusCode;
    }

    public Set<Programme> getProgrammes() {
        return programmes;
    }

    public String getOfficerName() {
        return officerName;
    }

    public String getOfficerDesignation() {
        return officerDesignation;
    }

    public String getOfficerSignatureReference() {
        return officerSignatureReference;
    }

    public LocalDate getOfficerSignedDate() {
        return officerSignedDate;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void create(String firstName, String middleName, String lastName, String idNumber, LocalDate applicationDate, LocalDate applicantSignedDate,
                       LocalDate dateOfBirth, String postalAddress, String physicalAddress, List<String> telephoneContacts, String sexCode, String maritalStatusCode,
                       Village village, Set<Programme> programmes, String creator) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.idNumber = idNumber;
        this.applicationDate = applicationDate;
        this.applicantSignedDate = applicantSignedDate;
        this.dateOfBirth = dateOfBirth;
        this.postalAddress = postalAddress;
        this.physicalAddress = physicalAddress;
        this.telephoneContacts.clear();
        if (telephoneContacts != null) this.telephoneContacts.addAll(telephoneContacts);
        this.sexCode = sexCode;
        this.maritalStatusCode = maritalStatusCode;
        this.village = village;
        this.programmes.clear();
        if (programmes != null) this.programmes.addAll(programmes);
        this.creatorUsername = creator;
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void update(String firstName, String middleName, String lastName, String idNumber, LocalDate applicationDate, LocalDate applicantSignedDate, LocalDate dateOfBirth,
                       String postalAddress, String physicalAddress, List<String> telephoneContacts, String sexCode, String maritalStatusCode, Village village, Set<Programme> programmes) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.idNumber = idNumber;
        this.applicationDate = applicationDate;
        this.applicantSignedDate = applicantSignedDate;
        this.dateOfBirth = dateOfBirth;
        this.postalAddress = postalAddress;
        this.physicalAddress = physicalAddress;
        this.sexCode = sexCode;
        this.maritalStatusCode = maritalStatusCode;
        this.telephoneContacts.clear();
        if (telephoneContacts != null) this.telephoneContacts.addAll(telephoneContacts);
        this.village = village;
        this.programmes.clear();
        this.programmes.addAll(programmes);
        this.updatedAt = OffsetDateTime.now();
    }

    public void transition(ApplicationStatus next, String reason) {
        this.status = next;
        this.decisionReason = reason;
        this.updatedAt = OffsetDateTime.now();
    }

    public void completeOfficialUse(String name, String designation, String reference, LocalDate signedDate) {
        this.officerName = name;
        this.officerDesignation = designation;
        this.officerSignatureReference = reference;
        this.officerSignedDate = signedDate;
        this.updatedAt = OffsetDateTime.now();
    }
}
