package tz.mtanav.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    private String email;

    private String identifier;

    @NotBlank(message = "Password is required")
    private String password;

    public String resolvedIdentifier() {
        if (identifier != null && !identifier.isBlank()) {
            return identifier.trim();
        }
        return email != null ? email.trim() : "";
    }
}
