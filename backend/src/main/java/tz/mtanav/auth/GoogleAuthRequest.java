package tz.mtanav.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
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
    @JsonAlias({"area", "areaStreet"})
    private String areaStreet;
    private String city;
    private Double latitude;
    private Double longitude;
    private String phoneNumber;
}
