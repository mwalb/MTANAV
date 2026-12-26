package tz.mtanav.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpRequest {
    @NotBlank(message = "Phone number is required")
    private String phoneNumber;

    @NotBlank(message = "Purpose is required")
    private String purpose; // LOGIN, REGISTER, RESET_PASSWORD

    private String channel; // WHATSAPP or SMS
}
