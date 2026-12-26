package tz.mtanav.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpVerifyRequest {
    @NotBlank(message = "Phone number is required")
    private String phoneNumber;

    @NotBlank(message = "Verification code is required")
    private String code;

    @NotBlank(message = "Purpose is required")
    private String purpose; // LOGIN or REGISTER

    // Optional signup fields (when purpose == REGISTER)
    private String fullName;
    private String role; // CUSTOMER or BUSINESS_OWNER
    private String shopName;
    @JsonAlias({"area", "areaStreet"})
    private String areaStreet;
    private String city;
    private Double latitude;
    private Double longitude;
}
