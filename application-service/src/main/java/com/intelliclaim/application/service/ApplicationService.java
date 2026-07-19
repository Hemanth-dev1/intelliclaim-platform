package com.intelliclaim.application.service;

import com.intelliclaim.application.dto.*;
import com.intelliclaim.application.event.ApplicationSubmittedEvent;
import com.intelliclaim.application.model.LoanApplication;
import com.intelliclaim.application.model.LoanStatus;
import com.intelliclaim.application.repository.ApplicationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applicationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationService(ApplicationRepository applicationRepository,
                               ApplicationEventPublisher eventPublisher) {
        this.applicationRepository = applicationRepository;
        this.eventPublisher = eventPublisher;
    }

    // ---------- Create (Customer only) ----------

    @Transactional
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApplicationResponse create(CreateApplicationRequest request, Long customerId) {
        var entity = new LoanApplication(
                customerId,
                request.getApplicantName(),
                request.getLoanAmount(),
                request.getLoanType()
        );
        entity = applicationRepository.save(entity);
        log.info("Application #{} created by customer {}", entity.getId(), customerId);

        // Publish domain event to Kafka
        eventPublisher.publishApplicationSubmitted(new ApplicationSubmittedEvent(
                entity.getId(), customerId, entity.getLoanAmount(), entity.getLoanType()));

        return ApplicationResponse.from(entity);
    }

    // ---------- Get by ID (any authenticated user) ----------

    @PreAuthorize("isAuthenticated()")
    public ApplicationResponse getById(Long id) {
        var entity = applicationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + id));
        return ApplicationResponse.from(entity);
    }

    // ---------- List (paginated, role-aware) ----------

    @PreAuthorize("isAuthenticated()")
    public PagedResponse<ApplicationResponse> list(int page, int size,
                                                    Long currentUserId, String currentUserRole) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());

        Page<LoanApplication> result;

        if ("CUSTOMER".equals(currentUserRole)) {
            // Customers see only their own applications
            result = applicationRepository.findByCustomerId(currentUserId, pageRequest);
        } else {
            // Agents and underwriters see all applications
            result = applicationRepository.findAll(pageRequest);
        }

        var content = result.getContent().stream()
                .map(ApplicationResponse::from)
                .collect(Collectors.toList());

        return new PagedResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    // ---------- Update status (Agent / Underwriter only) ----------

    @Transactional
    @PreAuthorize("hasAnyRole('AGENT', 'UNDERWRITER', 'ADMIN')")
    public ApplicationResponse updateStatus(Long id, UpdateStatusRequest request) {
        var entity = applicationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + id));

        // Prevent transitioning FROM a terminal state
        if (entity.getStatus() == LoanStatus.APPROVED || entity.getStatus() == LoanStatus.REJECTED) {
            throw new IllegalStateException(
                    "Cannot change status of a " + entity.getStatus().name().toLowerCase() + " application");
        }

        LoanStatus newStatus = request.getStatus();

        // Ensure valid transitions
        if (entity.getStatus() == LoanStatus.SUBMITTED && newStatus != LoanStatus.UNDER_REVIEW) {
            throw new IllegalStateException(
                    "Submitted applications can only move to UNDER_REVIEW, not " + newStatus);
        }
        if (entity.getStatus() == LoanStatus.UNDER_REVIEW &&
                newStatus != LoanStatus.APPROVED && newStatus != LoanStatus.REJECTED) {
            throw new IllegalStateException(
                    "Applications under review can only move to APPROVED or REJECTED, not " + newStatus);
        }

        entity.setStatus(newStatus);
        entity = applicationRepository.save(entity);

        log.info("Application #{} status updated to {} by role {}", id, newStatus, getCurrentUserRole());

        return ApplicationResponse.from(entity);
    }

    // ---------- Helper ----------

    private String getCurrentUserRole() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication();
        if (auth != null && auth.getAuthorities() != null) {
            return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        }
        return "UNKNOWN";
    }
}
