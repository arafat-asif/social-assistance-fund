package ke.go.socialassistance.web;

import jakarta.validation.Valid;
import ke.go.socialassistance.dto.*;
import ke.go.socialassistance.service.ApplicationService;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse create(@Valid @RequestBody ApplicationRequest request, Authentication auth) {
        return service.create(request, auth.getName());
    }

    @PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable Integer id, @RequestHeader("If-Match") long expectedVersion, @Valid @RequestBody ApplicationRequest request, Authentication auth) {
        return service.update(id, request, auth.getName(), expectedVersion);
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@PathVariable Integer id) {
        return service.getResponse(id);
    }

    @GetMapping
    public Page<ApplicationResponse> search(@RequestParam(required = false) String name, @RequestParam(required = false) String status,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                            @RequestParam(required = false) Integer programmeId, @RequestParam(required = false) Integer countyId,
                                            @RequestParam(required = false) Integer subCountyId, @RequestParam(required = false) Integer locationId,
                                            @RequestParam(required = false) Integer subLocationId, @RequestParam(required = false) Integer villageId,
                                            @PageableDefault(size = 2, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        if (pageable.getPageSize() > 100) throw new IllegalArgumentException("Page size must not exceed 100");
        if (from != null && to != null && from.isAfter(to))
            throw new IllegalArgumentException("From date must not be after to date");
        return service.search(name, status, from, to, programmeId, countyId, subCountyId, locationId, subLocationId, villageId, pageable);
    }

    @PostMapping("/{id}/official-use")
    public ApplicationResponse officialUse(@PathVariable Integer id, @Valid @RequestBody OfficialUseRequest request, Authentication auth) {
        return service.officialUse(id, request, auth.getName());
    }

    @PostMapping("/{id}/workflow/{action}")
    public ApplicationResponse transition(@PathVariable Integer id, @PathVariable String action, @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey, @RequestBody(required = false) DecisionRequest request, Authentication auth) {
        return service.transition(id, action, request == null ? null : request.reason(), auth.getName(), idempotencyKey);
    }
}
