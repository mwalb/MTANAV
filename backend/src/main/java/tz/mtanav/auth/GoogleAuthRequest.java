package tz.mtanav.auth;

import lombok.Data;

@Data
public class GoogleAuthRequest {
    private String idToken;
    private String accessToken;
    private String email;
    private String fullName;
    private String googleSub;
    private String role; // CUSTOMER or BUSINESS_OWNER
    private String shopName;
    private String areaStreet;
    private String city;
    private Double latitude;
    private Double longitude;
    private String phoneNumber;
}
