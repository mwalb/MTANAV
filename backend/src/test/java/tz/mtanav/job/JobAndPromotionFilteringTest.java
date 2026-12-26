package tz.mtanav.job;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.business.VerificationStatus;
import tz.mtanav.promotion.Promotion;
import tz.mtanav.promotion.PromotionDto;
import tz.mtanav.promotion.PromotionService;
import tz.mtanav.user.User;
import tz.mtanav.user.UserRepository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class JobAndPromotionFilteringTest {

    @Autowired
    private JobService jobService;

    @Autowired
    private LocalJobRepository jobRepository;

    @Autowired
    private PromotionService promotionService;

    @Autowired
    private BusinessRepository businessRepository;

    @Autowired
    private UserRepository userRepository;

    private User poster;
    private Business business;

    @BeforeEach
    void setUp() {
        poster = new User();
        poster.setEmail("poster@test.com");
        poster.setFullName("Poster User");
        poster.setPassword("hashedpass");
        poster.setPhoneNumber("+255700555666");
        poster = userRepository.save(poster);

        business = new Business();
        business.setName("Test Cargo & Logistics");
        business.setOwner(poster);
        business.setAddress("Kariakoo");
        business.setCity("Dar es Salaam");
        business.setLatitude(-6.8182);
        business.setLongitude(39.2778);
        business.setVerificationStatus(VerificationStatus.VERIFIED);
        business = businessRepository.save(business);

        // Seed test jobs
        LocalJob job1 = new LocalJob();
        job1.setTitle("Delivery Courier Rider");
        job1.setCategory("Delivery and logistics");
        job1.setDescription("Deliver parcels in Dar es Salaam");
        job1.setLocation("Kariakoo, Dar es Salaam");
        job1.setBudgetAmount(new BigDecimal("350000.00"));
        job1.setEmploymentType("PART_TIME");
        job1.setPublicationStatus("PUBLISHED");
        job1.setStatus("OPEN");
        job1.setPosterId(poster.getId());
        job1.setBusinessId(business.getId());
        jobRepository.save(job1);

        LocalJob job2 = new LocalJob();
        job2.setTitle("Full Stack Software Developer");
        job2.setCategory("Technology and IT");
        job2.setDescription("Build mobile app features in Kotlin");
        job2.setLocation("Posta, Dar es Salaam");
        job2.setBudgetAmount(new BigDecimal("1200000.00"));
        job2.setEmploymentType("FULL_TIME");
        job2.setPublicationStatus("PUBLISHED");
        job2.setStatus("OPEN");
        job2.setPosterId(poster.getId());
        job2.setBusinessId(business.getId());
        jobRepository.save(job2);

        LocalJob job3 = new LocalJob();
        job3.setTitle("Full Time Delivery Van Driver");
        job3.setCategory("Delivery and logistics");
        job3.setDescription("Heavy cargo van driver");
        job3.setLocation("Ubungo, Dar es Salaam");
        job3.setBudgetAmount(new BigDecimal("500000.00"));
        job3.setEmploymentType("FULL_TIME");
        job3.setPublicationStatus("PUBLISHED");
        job3.setStatus("OPEN");
        job3.setPosterId(poster.getId());
        job3.setBusinessId(business.getId());
        jobRepository.save(job3);

        // Seed test promotion
        Promotion promo = new Promotion();
        promo.setBusinessId(business.getId());
        promo.setTitle("Express Delivery 20% Discount");
        promo.setDescription("Get 20% off express parcel delivery this week!");
        promo.setCategory("Services & Repairs");
        promo.setOriginalPrice(new BigDecimal("15000.00"));
        promo.setPromotionalPrice(new BigDecimal("12000.00"));
        promo.setOfferType("DISCOUNT");
        promo.setStatus("ACTIVE");
        promo.setStartDate(OffsetDateTime.now().minusDays(1));
        promo.setExpiryDate(OffsetDateTime.now().plusDays(10));
        promotionService.createPromotion(poster.getId(), promo);
    }

    @Test
    void testJobCategoryFiltering() {
        // Test filtering by Delivery & Logistics
        List<JobDto> deliveryJobs = jobService.getPublishedJobs(null, "Delivery & Logistics", null, null);
        assertFalse(deliveryJobs.isEmpty());
        assertTrue(deliveryJobs.stream().allMatch(j -> j.getCategory().toLowerCase().contains("delivery") || j.getCategory().toLowerCase().contains("logistics")));

        // Test filtering by Technology
        List<JobDto> techJobs = jobService.getPublishedJobs(null, "Technology", null, null);
        assertFalse(techJobs.isEmpty());
        assertTrue(techJobs.stream().allMatch(j -> j.getCategory().toLowerCase().contains("technology") || j.getCategory().toLowerCase().contains("it")));
    }

    @Test
    void testJobTypeFiltering() {
        // Test filtering by PART_TIME
        List<JobDto> partTimeJobs = jobService.getPublishedJobs(null, null, "PART_TIME", null);
        assertEquals(1, partTimeJobs.size());
        assertEquals("Delivery Courier Rider", partTimeJobs.get(0).getTitle());

        // Test filtering by FULL_TIME
        List<JobDto> fullTimeJobs = jobService.getPublishedJobs(null, null, "FULL_TIME", null);
        assertEquals(2, fullTimeJobs.size());
    }

    @Test
    void testCombinedCategoryAndJobTypeFiltering() {
        // Category = Delivery & Logistics AND JobType = PART_TIME -> only 1 result (Rider)
        List<JobDto> combined = jobService.getPublishedJobs(null, "Delivery & Logistics", "PART_TIME", null);
        assertEquals(1, combined.size());
        assertEquals("Delivery Courier Rider", combined.get(0).getTitle());
    }

    @Test
    void testPromotionCategoryFiltering() {
        List<PromotionDto> promos = promotionService.getActivePromotions(null, "Services & Repairs", null, null);
        assertFalse(promos.isEmpty());
        assertEquals("Express Delivery 20% Discount", promos.get(0).getTitle());

        // Null parameters must succeed cleanly without PostgreSQL lower(bytea) errors
        List<PromotionDto> allActive = promotionService.getActivePromotions(null, null, null, null);
        assertFalse(allActive.isEmpty());
    }

    @Test
    void testExpiredPromotionsHiddenAndCannotBeSaved() {
        Promotion expired = new Promotion();
        expired.setBusinessId(business.getId());
        expired.setTitle("Expired Weekend Flash Deal");
        expired.setDescription("Already ended offer");
        expired.setCategory("Electronics");
        expired.setOriginalPrice(new BigDecimal("50000.00"));
        expired.setPromotionalPrice(new BigDecimal("30000.00"));
        expired.setOfferType("FLASH_SALE");
        expired.setStatus("ACTIVE");
        expired.setStartDate(OffsetDateTime.now().minusDays(14));
        expired.setExpiryDate(OffsetDateTime.now().minusDays(1));
        PromotionDto savedExpired = promotionService.createPromotion(poster.getId(), expired);

        List<PromotionDto> active = promotionService.getActivePromotions(null, null, null, null);
        assertTrue(active.stream().noneMatch(p -> p.getId().equals(savedExpired.getId())));

        assertThrows(IllegalStateException.class, () ->
                promotionService.savePromotion(poster.getId(), savedExpired.getId()));
    }

    @Test
    void testExpiredJobsHiddenAndUrgentSortedFirst() {
        LocalJob expiredJob = new LocalJob();
        expiredJob.setTitle("Expired Loading Gig");
        expiredJob.setCategory("Temporary and casual work");
        expiredJob.setDescription("Past deadline job");
        expiredJob.setLocation("Kariakoo, Dar es Salaam");
        expiredJob.setBudgetAmount(new BigDecimal("25000.00"));
        expiredJob.setEmploymentType("CASUAL");
        expiredJob.setPayFrequency("DAILY");
        expiredJob.setPublicationStatus("PUBLISHED");
        expiredJob.setStatus("OPEN");
        expiredJob.setPosterId(poster.getId());
        expiredJob.setBusinessId(business.getId());
        expiredJob.setApplicationDeadline(OffsetDateTime.now().minusDays(2));
        LocalJob savedExpired = jobRepository.save(expiredJob);

        LocalJob urgentDailyJob = new LocalJob();
        urgentDailyJob.setTitle("Urgent Casual Loader");
        urgentDailyJob.setCategory("Temporary and casual work");
        urgentDailyJob.setDescription("Starts today at Kariakoo");
        urgentDailyJob.setLocation("Kariakoo, Dar es Salaam");
        urgentDailyJob.setBudgetAmount(new BigDecimal("25000.00"));
        urgentDailyJob.setEmploymentType("CASUAL");
        urgentDailyJob.setPayFrequency("DAILY");
        urgentDailyJob.setUrgent(true);
        urgentDailyJob.setStartsToday(true);
        urgentDailyJob.setAllowDirectContact(true);
        urgentDailyJob.setPublicationStatus("PUBLISHED");
        urgentDailyJob.setStatus("OPEN");
        urgentDailyJob.setPosterId(poster.getId());
        urgentDailyJob.setBusinessId(business.getId());
        urgentDailyJob.setApplicationDeadline(OffsetDateTime.now().plusDays(3));
        jobRepository.save(urgentDailyJob);

        // Default feed hides expired jobs and sorts Starts Today / Urgent first
        List<JobDto> activeFeed = jobService.getPublishedJobs(null, null, null, null);
        assertTrue(activeFeed.stream().noneMatch(j -> j.getId().equals(savedExpired.getId())));
        assertEquals("Urgent Casual Loader", activeFeed.get(0).getTitle());
        assertEquals("Test Cargo & Logistics", activeFeed.get(0).getBusinessName());
        assertEquals(Boolean.TRUE, activeFeed.get(0).getBusinessVerified());
        assertEquals(-6.8182, activeFeed.get(0).getBusinessLatitude());
        assertEquals(39.2778, activeFeed.get(0).getBusinessLongitude());
        assertEquals(Boolean.TRUE, activeFeed.get(0).getAllowDirectContact());
        assertEquals(Boolean.TRUE, activeFeed.get(0).getStartsToday());

        // Pay frequency filter returns daily pay jobs
        List<JobDto> dailyJobs = jobService.getPublishedJobs(null, "Casual / Vibarua", null, null, "DAILY", false);
        assertEquals(1, dailyJobs.size());
        assertEquals("Urgent Casual Loader", dailyJobs.get(0).getTitle());

        // Expired job cannot be applied to
        assertThrows(RuntimeException.class, () ->
                jobService.applyForJob(poster.getId(), savedExpired.getId(), null, "Ready", "Juma", "+255712345678", "Sinza", null));

        // 1-tap quick apply persists applicant area & optional note without mandatory rate or CV
        JobApplicationDto app = jobService.applyForJob(
                poster.getId(),
                activeFeed.get(0).getId(),
                null,
                "Nina uzoefu miaka 2",
                "Juma Hamisi",
                "+255712345678",
                "Sinza",
                null
        );
        assertEquals("Juma Hamisi", app.getApplicantName());
        assertEquals("+255712345678", app.getApplicantPhone());
        assertEquals("Sinza", app.getApplicantArea());
        assertNull(app.getCvUrl());
    }
}
