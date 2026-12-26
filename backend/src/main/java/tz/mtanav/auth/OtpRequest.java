package tz.mtanav.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpRequest {
    @NotBlank(message = "Phone number is required")
    private String phoneNumber;

    // Optional; defaults to REGISTER when signup fields are present, otherwise LOGIN
    private String purpose; // LOGIN, REGISTER, RESET_PASSWORD

    private String channel; // WHATSAPP or SMS

    // Optional Business Owner Step 2 metadata accepted cleanly by /api/auth/otp/request
    private String fullName;
    private String shopName;
    @JsonAlias({"area", "areaStreet"})
    private String areaStreet;
    private Double latitude;
    private Double longitude;
}
