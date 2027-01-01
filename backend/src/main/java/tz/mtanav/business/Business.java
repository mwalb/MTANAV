package tz.mtanav.business;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import tz.mtanav.user.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "businesses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 30)
    private String phone;

    @Column(name = "whatsapp", length = 30)
    private String whatsapp;

    @Column(name = "opening_hours", length = 160)
    private String openingHours;

    @Builder.Default
    @Column(name = "is_published", nullable = false)
    private boolean published = true;

    @Column(length = 180)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    private VerificationStatus verificationStatus;

    @Column(name = "supports_delivery", nullable = false)
    private boolean supportsDelivery;

    @Column(name = "supports_pickup", nullable = false)
    private boolean supportsPickup;

    @Builder.Default
    @Column(name = "ships_nationwide", nullable = false)
    private boolean shipsNationwide = false;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(length = 100)
    private String region;

    @Column(length = 100)
    private String country;

    @Column(name = "building_name", length = 150)
    private String buildingName;

    @Column(length = 20)
    private String floor;

    @Column(name = "shop_number", length = 30)
    private String shopNumber;

    @Column(length = 150)
    private String street;

    @Column(length = 150)
    private String landmark;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    @Column(name = "website_url", length = 300)
    private String websiteUrl;

    @Column(name = "verification_id_type", length = 30)
    private String verificationIdType; // NIDA, TIN, SHOP_PHOTO

    @Column(name = "verification_id_number", length = 100)
    private String verificationIdNumber;

    @Column(name = "verification_photo_url", columnDefinition = "TEXT")
    private String verificationPhotoUrl;

    @Column(name = "verification_latitude")
    private Double verificationLatitude;

    @Column(name = "verification_longitude")
    private Double verificationLongitude;

    @Column(name = "verification_submitted_at")
    private java.time.OffsetDateTime verificationSubmittedAt;

    @Builder.Default
    @Column(name = "shop_views", nullable = false)
    private Integer shopViews = 0;

    @Builder.Default
    @Column(name = "map_clicks", nullable = false)
    private Integer mapClicks = 0;

    @Builder.Default
    @Column(name = "whatsapp_leads", nullable = false)
    private Integer whatsappLeads = 0;

    @Builder.Default
    private Double rating = 0.0;

    @Builder.Default
    @Column(name = "review_count")
    private Integer reviewCount = 0;

    @Builder.Default
    @Column(name = "paid_photo_allowance")
    private Integer paidPhotoAllowance = 0;

    @OneToMany(mappedBy = "business", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<BusinessImage> images = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
