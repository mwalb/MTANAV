package tz.mtanav.business;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BusinessDto {
    private Long id;
    private Long ownerId;
    private String name;
    private String description;
    private String phone;
    private String whatsapp;
    private String openingHours;
    @Builder.Default
    @com.fasterxml.jackson.annotation.JsonProperty("isPublished")
    private boolean published = true;
    private String email;
    private String verificationStatus;
    private String verificationIdType;
    private String verificationIdNumber;
    private String verificationPhotoUrl;
    private Double verificationLatitude;
    private Double verificationLongitude;
    private OffsetDateTime verificationSubmittedAt;
    private boolean supportsDelivery;
    private boolean supportsPickup;
    private boolean shipsNationwide;
    private Double latitude;
    private Double longitude;
    private String address;
    private String city;
    private String region;
    private String country;
    private String buildingName;
    private String floor;
    private String shopNumber;
    private String street;
    private String landmark;
    private String logoUrl;
    private String websiteUrl;
    private Double rating;
    private Integer reviewCount;
    private Integer paidPhotoAllowance;
    private List<String> imageUrls;
    private Integer shopViews;
    private Integer mapClicks;
    private Integer whatsappLeads;
}
