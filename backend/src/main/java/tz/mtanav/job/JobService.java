package tz.mtanav.job;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.business.VerificationStatus;
import tz.mtanav.user.User;
import tz.mtanav.user.UserRepository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class JobService {

    private final LocalJobRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;

    public JobService(LocalJobRepository jobRepository,
                      JobApplicationRepository applicationRepository,
                      BusinessRepository businessRepository,
                      UserRepository userRepository) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
    }

    public List<JobDto> getPublishedJobs(String query, String category, String employmentType, String location) {
        return getPublishedJobs(query, category, employmentType, location, null, false);
    }

    public List<JobDto> getPublishedJobs(String query,
                                         String category,
                                         String employmentType,
                                         String location,
                                         String payFrequency,
                                         boolean includeExpired) {
        String normQuery = normalize(query);
        String normCategory = normalize(category);
        String normType = normalize(employmentType);
        String normLocation = normalize(location);
        String normPayFreq = normalize(payFrequency);

        List<LocalJob> published = jobRepository.findByPublicationStatusOrderByCreatedAtDesc("PUBLISHED");
        OffsetDateTime now = OffsetDateTime.now();

        return published.stream()
                .map(job -> toDto(job, now))
                .filter(dto -> includeExpired || !Boolean.TRUE.equals(dto.getExpired()))
                .filter(dto -> normQuery == null || matchesQuery(dto, normQuery))
                .filter(dto -> normCategory == null || matchesCategory(normCategory, dto.getCategory()))
                .filter(dto -> normType == null || (dto.getEmploymentType() != null && dto.getEmploymentType().equalsIgnoreCase(normType)))
                .filter(dto -> normLocation == null || matchesLocation(dto, normLocation))
                .filter(dto -> normPayFreq == null || matchesPayFrequency(dto, normPayFreq))
                .sorted(Comparator
                        .comparing((JobDto d) -> Boolean.TRUE.equals(d.getExpired()))
                        .thenComparing((JobDto d) -> !Boolean.TRUE.equals(d.getStartsToday()))
                        .thenComparing((JobDto d) -> !Boolean.TRUE.equals(d.getIsUrgent()))
                        .thenComparing(JobDto::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    public JobDto getJobById(Long id) {
        LocalJob job = jobRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Job listing not found with ID: " + id));
        return toDto(job, OffsetDateTime.now());
    }

    @Transactional
    public JobDto createJob(Long posterUserId, LocalJob jobPayload) {
        jobPayload.setPosterId(posterUserId);
        if (jobPayload.getPublicationStatus() == null || jobPayload.getPublicationStatus().isBlank()) {
            jobPayload.setPublicationStatus("PUBLISHED");
        }
        if (jobPayload.getStatus() == null || jobPayload.getStatus().isBlank()) {
            jobPayload.setStatus("OPEN");
        }
        if (jobPayload.getCurrency() == null || jobPayload.getCurrency().isBlank()) {
            jobPayload.setCurrency("TZS");
        }
        if (jobPayload.getBusinessId() == null) {
            businessRepository.findByOwnerId(posterUserId).stream()
                    .findFirst()
                    .ifPresent(b -> jobPayload.setBusinessId(b.getId()));
        }
        LocalJob saved = jobRepository.save(jobPayload);
        return toDto(saved, OffsetDateTime.now());
    }

    @Transactional
    public JobDto updateJob(Long posterUserId, Long jobId, LocalJob jobPayload) {
        LocalJob existing = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        if (!existing.getPosterId().equals(posterUserId)) {
            throw new RuntimeException("Unauthorized: You can only edit your own job listings");
        }

        if (jobPayload.getTitle() != null) existing.setTitle(jobPayload.getTitle());
        if (jobPayload.getCategory() != null) existing.setCategory(jobPayload.getCategory());
        if (jobPayload.getDescription() != null) existing.setDescription(jobPayload.getDescription());
        if (jobPayload.getLocation() != null) existing.setLocation(jobPayload.getLocation());
        if (jobPayload.getBudgetAmount() != null) existing.setBudgetAmount(jobPayload.getBudgetAmount());
        if (jobPayload.getEmploymentType() != null) existing.setEmploymentType(jobPayload.getEmploymentType());
        if (jobPayload.getPayType() != null) existing.setPayType(jobPayload.getPayType());
        if (jobPayload.getPayAmountMin() != null) existing.setPayAmountMin(jobPayload.getPayAmountMin());
        if (jobPayload.getPayAmountMax() != null) existing.setPayAmountMax(jobPayload.getPayAmountMax());
        if (jobPayload.getPayFrequency() != null) existing.setPayFrequency(jobPayload.getPayFrequency());
        if (jobPayload.getApplicationDeadline() != null) existing.setApplicationDeadline(jobPayload.getApplicationDeadline());
        if (jobPayload.getQualifications() != null) existing.setQualifications(jobPayload.getQualifications());
        if (jobPayload.getResponsibilities() != null) existing.setResponsibilities(jobPayload.getResponsibilities());
        if (jobPayload.getContactInstructions() != null) existing.setContactInstructions(jobPayload.getContactInstructions());
        if (jobPayload.getPublicationStatus() != null) existing.setPublicationStatus(jobPayload.getPublicationStatus());
        if (jobPayload.getStatus() != null) existing.setStatus(jobPayload.getStatus());
        existing.setAllowDirectContact(jobPayload.isAllowDirectContact());
        existing.setUrgent(jobPayload.isUrgent());
        existing.setStartsToday(jobPayload.isStartsToday());
        if (jobPayload.getContactPhone() != null) existing.setContactPhone(jobPayload.getContactPhone());

        existing.setUpdatedAt(OffsetDateTime.now());
        return toDto(jobRepository.save(existing), OffsetDateTime.now());
    }

    @Transactional
    public JobDto updateJobPublicationStatus(Long posterUserId, Long jobId, String newPublicationStatus) {
        LocalJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));
        if (!job.getPosterId().equals(posterUserId)) {
            throw new RuntimeException("Unauthorized: You can only update status for your own job listings");
        }
        job.setPublicationStatus(newPublicationStatus.toUpperCase());
        job.setUpdatedAt(OffsetDateTime.now());
        return toDto(jobRepository.save(job), OffsetDateTime.now());
    }

    public List<JobDto> getOwnerJobs(Long posterUserId) {
        OffsetDateTime now = OffsetDateTime.now();
        return jobRepository.findByPosterId(posterUserId)
                .stream().map(job -> toDto(job, now)).collect(Collectors.toList());
    }

    @Transactional
    public JobApplicationDto applyForJob(Long userId, Long jobId, BigDecimal proposedRate, String coverNote) {
        return applyForJob(userId, jobId, proposedRate, coverNote, null, null, null, null);
    }

    @Transactional
    public JobApplicationDto applyForJob(Long userId,
                                         Long jobId,
                                         BigDecimal proposedRate,
                                         String coverNote,
                                         String applicantName,
                                         String applicantPhone,
                                         String applicantArea,
                                         String cvUrl) {
        LocalJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        if (!"PUBLISHED".equalsIgnoreCase(job.getPublicationStatus()) || "CLOSED".equalsIgnoreCase(job.getStatus())) {
            throw new RuntimeException("This job listing is no longer open for applications");
        }

        if (isJobExpired(job, OffsetDateTime.now())) {
            throw new RuntimeException("This job listing has expired and is no longer accepting applications");
        }

        // Prevent duplicate active applications
        List<String> inactiveStatuses = Arrays.asList("WITHDRAWN", "REJECTED");
        if (applicationRepository.existsByJobIdAndProviderIdAndStatusNotIn(jobId, userId, inactiveStatuses)) {
            throw new RuntimeException("You have already submitted an active application for this job");
        }

        User user = userRepository.findById(userId).orElse(null);

        JobApplication application = new JobApplication();
        application.setJobId(jobId);
        application.setProviderId(userId);
        application.setProposedRate(proposedRate != null ? proposedRate : job.getBudgetAmount());
        application.setCoverNote(coverNote != null ? coverNote.trim() : "");
        application.setStatus("SUBMITTED");

        String resolvedName = normalize(applicantName);
        if (resolvedName == null && user != null) resolvedName = user.getFullName();
        application.setApplicantName(resolvedName);

        String resolvedPhone = normalize(applicantPhone);
        if (resolvedPhone == null && user != null) resolvedPhone = user.getPhoneNumber();
        application.setApplicantPhone(resolvedPhone);

        if (user != null) {
            application.setApplicantEmail(user.getEmail());
        }

        application.setApplicantArea(normalize(applicantArea));
        application.setCvUrl(normalize(cvUrl));

        JobApplication saved = applicationRepository.save(application);
        return toApplicationDto(saved, job.getTitle());
    }

    @Transactional(readOnly = true)
    public List<JobApplicationDto> getMyApplications(Long userId) {
        List<JobApplication> apps = applicationRepository.findByProviderId(userId);
        if (apps.isEmpty()) return List.of();
        Set<Long> jobIds = apps.stream().map(JobApplication::getJobId).collect(Collectors.toSet());
        Map<Long, String> titleById = jobRepository.findAllById(jobIds).stream()
                .collect(Collectors.toMap(LocalJob::getId, LocalJob::getTitle, (a, b) -> a));
        return apps.stream()
                .map(app -> toApplicationDto(app, titleById.getOrDefault(app.getJobId(), "Job #" + app.getJobId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public JobApplicationDto withdrawApplication(Long userId, Long applicationId) {
        JobApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Application not found"));

        if (!app.getProviderId().equals(userId)) {
            throw new RuntimeException("Unauthorized: You can only withdraw your own applications");
        }

        app.setStatus("WITHDRAWN");
        app.setUpdatedAt(OffsetDateTime.now());
        JobApplication saved = applicationRepository.save(app);
        String title = jobRepository.findById(app.getJobId()).map(LocalJob::getTitle).orElse("Job #" + app.getJobId());
        return toApplicationDto(saved, title);
    }

    public List<JobApplicationDto> getApplicationsForJob(Long posterUserId, Long jobId) {
        LocalJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        if (!job.getPosterId().equals(posterUserId)) {
            throw new RuntimeException("Unauthorized: You do not own this job listing");
        }

        return applicationRepository.findByJobId(jobId).stream()
                .map(app -> toApplicationDto(app, job.getTitle()))
                .collect(Collectors.toList());
    }

    @Transactional
    public JobApplicationDto updateApplicationStatus(Long posterUserId, Long jobId, Long applicationId, String newStatus) {
        LocalJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        if (!job.getPosterId().equals(posterUserId)) {
            throw new RuntimeException("Unauthorized: You do not own this job listing");
        }

        JobApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Application not found"));

        if (!app.getJobId().equals(jobId)) {
            throw new RuntimeException("Application does not match specified job");
        }

        app.setStatus(newStatus.toUpperCase());
        app.setUpdatedAt(OffsetDateTime.now());
        JobApplication saved = applicationRepository.save(app);
        return toApplicationDto(saved, job.getTitle());
    }

    public List<String> getJobCategories() {
        return Arrays.asList(
                "Delivery",
                "Shop Assistant",
                "Casual / Vibarua",
                "Repairs & Fundi",
                "Hospitality",
                "Tech",
                "Office"
        );
    }

    private boolean isJobExpired(LocalJob job, OffsetDateTime now) {
        if ("CLOSED".equalsIgnoreCase(job.getStatus())) return true;
        if ("CLOSED".equalsIgnoreCase(job.getPublicationStatus())) return true;
        OffsetDateTime deadline = job.getApplicationDeadline();
        return deadline != null && deadline.isBefore(now);
    }

    private String normalize(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean matchesQuery(JobDto dto, String rawQuery) {
        String q = rawQuery.toLowerCase();
        return contains(dto.getTitle(), q)
                || contains(dto.getDescription(), q)
                || contains(dto.getQualifications(), q)
                || contains(dto.getResponsibilities(), q)
                || contains(dto.getLocation(), q)
                || contains(dto.getCategory(), q)
                || contains(dto.getBusinessName(), q)
                || contains(dto.getBusinessAddress(), q);
    }

    private boolean matchesLocation(JobDto dto, String rawLoc) {
        String loc = rawLoc.toLowerCase();
        return contains(dto.getLocation(), loc) || contains(dto.getBusinessAddress(), loc);
    }

    private boolean matchesPayFrequency(JobDto dto, String rawFreq) {
        String req = rawFreq.toLowerCase();
        String freq = dto.getPayFrequency() != null ? dto.getPayFrequency().toLowerCase() : "";
        String payType = dto.getPayType() != null ? dto.getPayType().toLowerCase() : "";
        return freq.contains(req) || payType.contains(req);
    }

    private boolean matchesCategory(String requestedRaw, String actualRaw) {
        if (actualRaw == null) return false;
        String req = requestedRaw.toLowerCase();
        String act = actualRaw.toLowerCase();
        if (req.equals("all") || req.equals("all categories")) return true;
        if (req.equals(act) || act.contains(req)) return true;
        if (req.contains("delivery") || req.contains("logistics")) {
            return act.contains("delivery") || act.contains("logistics") || act.contains("courier") || act.contains("rider");
        }
        if (req.contains("shop") || req.contains("retail") || req.contains("sales") || req.contains("assistant")) {
            return act.contains("shop") || act.contains("retail") || act.contains("sales") || act.contains("assistant") || act.contains("market");
        }
        if (req.contains("casual") || req.contains("vibarua") || req.contains("temp")) {
            return act.contains("casual") || act.contains("vibarua") || act.contains("temporary") || act.contains("loading");
        }
        if (req.contains("repair") || req.contains("fundi") || req.contains("construct") || req.contains("trade")) {
            return act.contains("repair") || act.contains("fundi") || act.contains("technical") || act.contains("construct") || act.contains("trade");
        }
        if (req.contains("hospit") || req.contains("food") || req.contains("clean")) {
            return act.contains("hospit") || act.contains("food") || act.contains("clean");
        }
        if (req.contains("tech") || req.contains("it")) {
            return act.contains("tech") || act.contains("it") || act.contains("software") || act.contains("repair");
        }
        if (req.contains("office") || req.contains("admin")) {
            return act.contains("office") || act.contains("admin");
        }
        if (req.contains("market")) {
            return act.contains("market") || act.contains("sales");
        }
        return false;
    }

    private boolean contains(String haystack, String needleLower) {
        return haystack != null && haystack.toLowerCase().contains(needleLower);
    }

    private JobDto toDto(LocalJob job, OffsetDateTime now) {
        JobDto dto = new JobDto();
        dto.setId(job.getId());
        dto.setTitle(job.getTitle());
        dto.setCategory(job.getCategory());
        dto.setDescription(job.getDescription());
        dto.setLocation(job.getLocation());
        dto.setBudgetAmount(job.getBudgetAmount());
        dto.setCurrency(job.getCurrency());
        dto.setStatus(job.getStatus());
        dto.setPublicationStatus(job.getPublicationStatus());
        dto.setPosterId(job.getPosterId());

        Business resolvedBusiness = null;
        if (job.getBusinessId() != null) {
            resolvedBusiness = businessRepository.findById(job.getBusinessId()).orElse(null);
        }
        if (resolvedBusiness == null && job.getPosterId() != null) {
            resolvedBusiness = businessRepository.findByOwnerId(job.getPosterId()).stream().findFirst().orElse(null);
        }

        if (resolvedBusiness != null) {
            dto.setBusinessId(resolvedBusiness.getId());
            dto.setBusinessName(resolvedBusiness.getName());
            dto.setBusinessVerified(resolvedBusiness.getVerificationStatus() == VerificationStatus.VERIFIED);
            dto.setBusinessVerificationStatus(
                    resolvedBusiness.getVerificationStatus() != null ? resolvedBusiness.getVerificationStatus().name() : "UNVERIFIED"
            );
            dto.setBusinessLatitude(resolvedBusiness.getLatitude());
            dto.setBusinessLongitude(resolvedBusiness.getLongitude());
            dto.setBusinessAddress(resolvedBusiness.getAddress());
        } else {
            dto.setBusinessId(job.getBusinessId());
            dto.setBusinessVerified(false);
            dto.setBusinessVerificationStatus("UNVERIFIED");
        }

        String resolvedPhone = normalize(job.getContactPhone());
        if (resolvedPhone == null && resolvedBusiness != null) {
            resolvedPhone = normalize(resolvedBusiness.getPhone());
        }
        if (resolvedPhone == null && job.getPosterId() != null) {
            resolvedPhone = userRepository.findById(job.getPosterId())
                    .map(User::getPhoneNumber)
                    .map(this::normalize)
                    .orElse(null);
        }
        dto.setBusinessPhone(resolvedPhone);

        dto.setAllowDirectContact(job.isAllowDirectContact());
        dto.setIsUrgent(job.isUrgent());
        dto.setStartsToday(job.isStartsToday());
        dto.setExpired(isJobExpired(job, now));

        dto.setEmploymentType(job.getEmploymentType());
        dto.setPayType(job.getPayType());
        dto.setPayAmountMin(job.getPayAmountMin());
        dto.setPayAmountMax(job.getPayAmountMax());
        dto.setPayFrequency(job.getPayFrequency());
        dto.setApplicationDeadline(job.getApplicationDeadline());
        dto.setQualifications(job.getQualifications());
        dto.setResponsibilities(job.getResponsibilities());
        dto.setContactInstructions(job.getContactInstructions());
        dto.setCreatedAt(job.getCreatedAt());
        return dto;
    }

    private JobApplicationDto toApplicationDto(JobApplication app, String jobTitle) {
        JobApplicationDto dto = new JobApplicationDto();
        dto.setId(app.getId());
        dto.setJobId(app.getJobId());
        dto.setJobTitle(jobTitle);
        dto.setProviderId(app.getProviderId());
        dto.setApplicantName(app.getApplicantName());
        dto.setApplicantEmail(app.getApplicantEmail());
        dto.setApplicantPhone(app.getApplicantPhone());
        dto.setApplicantArea(app.getApplicantArea());
        dto.setCvUrl(app.getCvUrl());
        dto.setProposedRate(app.getProposedRate());
        dto.setCoverNote(app.getCoverNote());
        dto.setStatus(app.getStatus());
        dto.setCreatedAt(app.getCreatedAt());
        return dto;
    }
}
