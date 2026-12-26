package tz.mtanav.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpRequestResponse {
    private String phoneNumber;
    private String purpose;
    private int expiresInSeconds;
    private String message;
    private String devCode;
}
