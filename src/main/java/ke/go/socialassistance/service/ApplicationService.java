package ke.go.socialassistance.service;

import ke.go.socialassistance.audit.*;
import ke.go.socialassistance.domain.*;
import ke.go.socialassistance.dto.*;
import ke.go.socialassistance.notification.*;
import ke.go.socialassistance.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class ApplicationService {
    private final SocialApplicationRepository applications;
    private final ProgrammeRepository programmes;
    private final VillageRepository villages;
    private final AuditEventRepository audits;
    private final NotificationOutboxRepository outbox;
    private final WorkflowIdempotencyKeyRepository idempotencyKeys;
    private final MeterRegistry metrics;

    public ApplicationService(SocialApplicationRepository applications, ProgrammeRepository programmes, VillageRepository villages,
                              AuditEventRepository audits, NotificationOutboxRepository outbox, WorkflowIdempotencyKeyRepository idempotencyKeys, MeterRegistry metrics) {
        this.applications = applications;
        this.programmes = programmes;
        this.villages = villages;
        this.audits = audits;
        this.outbox = outbox;
        this.idempotencyKeys = idempotencyKeys;
        this.metrics = metrics;
    }

    @Transactional
    public ApplicationResponse create(ApplicationRequest r, String actor) {
        validateDates(r.applicationDate(), r.applicantSignedDate(), null);
        SocialApplication a = new SocialApplication();
        a.create(blankToNull(r.firstName()), blankToNull(r.middleName()), blankToNull(r.lastName()), blankToNull(r.idNumber()), r.applicationDate(), r.applicantSignedDate(), r.dateOfBirth(), r.postalAddress(), r.physicalAddress(), r.telephoneContacts(), r.sexCode(), r.maritalStatusCode(), village(r.villageId()), programmeSet(r.programmeIds()), actor);
        SocialApplication saved = applications.saveAndFlush(a);
        audits.save(new AuditEvent(saved.getId(), "CREATED", actor, null, "DRAFT", null));
        metrics.counter("social_applications_created_total").increment();
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public ApplicationResponse update(Integer id, ApplicationRequest r, String actor, long expectedVersion) {
        SocialApplication a = get(id);
        if (a.getVersion() != expectedVersion)
            throw BusinessException.conflict("Stale application version. Reload the application before updating.");
        ensureCreator(a, actor);
        if (a.getStatus() != ApplicationStatus.DRAFT && a.getStatus() != ApplicationStatus.RETURNED_FOR_CORRECTION)
            throw BusinessException.conflict("Only DRAFT or RETURNED_FOR_CORRECTION applications may be edited");
        validateDates(r.applicationDate(), r.applicantSignedDate(), a.getOfficerSignedDate());
        String before = a.getStatus().name();
        a.update(blankToNull(r.firstName()), blankToNull(r.middleName()), blankToNull(r.lastName()), blankToNull(r.idNumber()), r.applicationDate(), r.applicantSignedDate(), r.dateOfBirth(), r.postalAddress(), r.physicalAddress(), r.telephoneContacts(), r.sexCode(), r.maritalStatusCode(), village(r.villageId()), programmeSet(r.programmeIds()));
        audits.save(new AuditEvent(id, "MODIFIED", actor, before, before, null, Map.of("changedFields", List.of("applicantDetails", "telephoneContacts", "location", "programmes"))));
        applications.flush();
        return ApplicationResponse.from(a);
    }

    @Transactional
    public ApplicationResponse officialUse(Integer id, OfficialUseRequest r, String actor) {
        SocialApplication a = get(id);
        if (a.getStatus() != ApplicationStatus.UNDER_REVIEW)
            throw BusinessException.conflict("Official-use details can only be completed during review");
        if (r.signedDate().isBefore(a.getApplicationDate()) || r.signedDate().isBefore(a.getApplicantSignedDate()))
            throw BusinessException.badRequest("Information collector signed date cannot precede the application or applicant signed date");
        a.completeOfficialUse(r.officerName(), r.designation(), r.signatureReference(), r.signedDate());
        audits.save(new AuditEvent(id, "OFFICIAL_USE_COMPLETED", actor, "UNDER_REVIEW", "UNDER_REVIEW", null, Map.of("changedFields", List.of("officerName", "officerDesignation", "officerSignatureReference", "officerSignedDate"))));
        applications.flush();
        return ApplicationResponse.from(a);
    }

    @Transactional
    public ApplicationResponse transition(Integer id, String action, String reason, String actor, String idempotencyKey) {
        String normalized = action.toLowerCase(Locale.ROOT);
        if (normalized.equals("submit") || normalized.equals("approve")) {
            if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 100)
                throw BusinessException.badRequest("A valid Idempotency-Key header is required for submission and approval");
            var existing = idempotencyKeys.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                var record = existing.get();
                if (!record.getApplicationId().equals(id) || !record.getActionName().equals(normalized))
                    throw BusinessException.conflict("Idempotency key was already used for a different operation");
                return ApplicationResponse.from(get(id));
            }
        }
        SocialApplication a = get(id);
        ApplicationStatus previous = a.getStatus(), next;
        switch (action.toLowerCase(Locale.ROOT)) {
            case "submit" -> {
                if (previous != ApplicationStatus.DRAFT && previous != ApplicationStatus.RETURNED_FOR_CORRECTION)
                    throw BusinessException.conflict("Only draft or returned applications can be submitted");
                validateForSubmission(a);
                ensureCreator(a, actor);
                next = ApplicationStatus.SUBMITTED;
            }
            case "start-review" -> {
                requireApprover();
                if (previous != ApplicationStatus.SUBMITTED)
                    throw BusinessException.conflict("Only submitted applications can enter review");
                next = ApplicationStatus.UNDER_REVIEW;
            }
            case "approve" -> {
                requireApprover();
                if (previous != ApplicationStatus.UNDER_REVIEW)
                    throw BusinessException.conflict("Only applications under review can be approved");
                if (blank(a.getOfficerName()) || blank(a.getOfficerDesignation()) || blank(a.getOfficerSignatureReference()) || a.getOfficerSignedDate() == null)
                    throw BusinessException.badRequest("Official-use section must be complete before approval");
                next = ApplicationStatus.APPROVED;
            }
            case "reject" -> {
                requireApprover();
                if (previous != ApplicationStatus.UNDER_REVIEW)
                    throw BusinessException.conflict("Only applications under review can be rejected");
                requireReason(reason, "Rejection reason is mandatory");
                next = ApplicationStatus.REJECTED;
            }
            case "return" -> {
                requireApprover();
                if (previous != ApplicationStatus.UNDER_REVIEW)
                    throw BusinessException.conflict("Only applications under review can be returned");
                requireReason(reason, "Correction reason is mandatory");
                next = ApplicationStatus.RETURNED_FOR_CORRECTION;
            }
            default -> throw BusinessException.badRequest("Unsupported workflow action");
        }
        a.transition(next, reason);
        audits.save(new AuditEvent(id, "WORKFLOW_TRANSITION", actor, previous.name(), next.name(), reason));
        metrics.counter("social_application_workflow_transitions_total", "to_status", next.name()).increment();
        if (normalized.equals("submit") || normalized.equals("approve"))
            idempotencyKeys.save(new WorkflowIdempotencyKey(idempotencyKey, id, normalized));
        if (next == ApplicationStatus.APPROVED || next == ApplicationStatus.REJECTED) {
            String eventKey = "application:" + id + ":" + next.name();
            outbox.save(new NotificationOutbox(id, eventKey, "SMS", a.getTelephoneContacts().isEmpty() ? null : a.getTelephoneContacts().get(0), Map.of("applicationId", id, "status", next.name())));
        }
        applications.flush();
        return ApplicationResponse.from(a);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getResponse(Integer id) {
        return ApplicationResponse.from(get(id));
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> search(String name, String status, LocalDate from, LocalDate to, Integer programmeId, Integer countyId, Integer subCountyId, Integer locationId, Integer subLocationId, Integer villageId, Pageable pageable) {
        Specification<SocialApplication> spec = (root, q, cb) -> cb.conjunction();
        if (name != null && !name.isBlank()) {
            String like = "%" + name.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, q, cb) -> cb.or(cb.like(cb.lower(root.get("firstName")), like), cb.like(cb.lower(root.get("middleName")), like), cb.like(cb.lower(root.get("lastName")), like)));
        }
        if (status != null && !status.isBlank()) {
            ApplicationStatus s;
            try {
                s = ApplicationStatus.valueOf(status.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw BusinessException.badRequest("Unknown application status");
            }
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), s));
        }
        if (from != null) spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("applicationDate"), from));
        if (to != null) spec = spec.and((root, q, cb) -> cb.lessThanOrEqualTo(root.get("applicationDate"), to));
        if (programmeId != null) spec = spec.and((root, q, cb) -> {
            q.distinct(true);
            return cb.equal(root.join("programmes").get("id"), programmeId);
        });
        if (countyId != null)
            spec = spec.and((root, q, cb) -> cb.equal(root.join("village").join("subLocation").join("location").join("subCounty").join("county").get("id"), countyId));
        if (subCountyId != null)
            spec = spec.and((root, q, cb) -> cb.equal(root.join("village").join("subLocation").join("location").join("subCounty").get("id"), subCountyId));
        if (locationId != null)
            spec = spec.and((root, q, cb) -> cb.equal(root.join("village").join("subLocation").join("location").get("id"), locationId));
        if (subLocationId != null)
            spec = spec.and((root, q, cb) -> cb.equal(root.join("village").join("subLocation").get("id"), subLocationId));
        if (villageId != null) spec = spec.and((root, q, cb) -> cb.equal(root.join("village").get("id"), villageId));
        return applications.findAll(spec, pageable).map(ApplicationResponse::from);
    }

    private SocialApplication get(Integer id) {
        return applications.findById(id).orElseThrow(BusinessException::notFound);
    }

    private Village village(Integer id) {
        return id == null ? null : villages.findById(id).orElseThrow(BusinessException::notFound);
    }

    private Set<Programme> programmeSet(Set<Integer> ids) {
        if (ids == null || ids.isEmpty()) return new LinkedHashSet<>();
        List<Programme> found = programmes.findAllByIdInAndActiveTrue(ids);
        if (found.size() != ids.size())
            throw BusinessException.badRequest("One or more programmes are invalid or inactive");
        return new LinkedHashSet<>(found);
    }

    private void ensureCreator(SocialApplication a, String actor) {
        if (!a.getCreatorUsername().equals(actor)) throw BusinessException.forbidden();
    }

    private void requireApprover() {
        if (!org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_APPROVER")))
            throw BusinessException.forbidden();
    }

    private void requireReason(String reason, String message) {
        if (reason == null || reason.isBlank()) throw BusinessException.badRequest(message);
    }

    private void validateDates(LocalDate application, LocalDate applicant, LocalDate collector) {
        if (application != null && applicant != null && applicant.isBefore(application))
            throw BusinessException.badRequest("Applicant signed date cannot precede application date");
        if (collector != null && (application == null || applicant == null || collector.isBefore(application) || collector.isBefore(applicant)))
            throw BusinessException.badRequest("Information collector signed date cannot precede either date");
    }

    private void validateForSubmission(SocialApplication a) {
        if (blank(a.getFirstName()) || blank(a.getLastName()) || blank(a.getIdNumber()) || a.getIdNumber().length() > 20 || !a.getIdNumber().matches("[A-Za-z0-9]{1,20}") || a.getApplicationDate() == null || a.getApplicantSignedDate() == null || a.getDateOfBirth() == null || blank(a.getPostalAddress()) || blank(a.getPhysicalAddress()) || (a.getTelephoneContacts() == null || a.getTelephoneContacts().isEmpty()) || blank(a.getSexCode()) || blank(a.getMaritalStatusCode()) || a.getVillage() == null || a.getProgrammes().isEmpty())
            throw BusinessException.badRequest("Complete all mandatory applicant details, addresses, location, telephone contacts, signature date and at least one programme before submission");
        validateDates(a.getApplicationDate(), a.getApplicantSignedDate(), null);
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private String blankToNull(String s) {
        return blank(s) ? null : s.trim();
    }
}
