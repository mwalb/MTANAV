package tz.mtanav.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.security.SecureRandom;
import java.util.Map;

@Slf4j
@Service
public class OtpDeliveryService {

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${mtanav.otp.webhook-url:}")
    private String webhookUrl;

    @Value("${mtanav.otp.expose-dev-code:false}")
    private boolean exposeDevCode;

    public String generateSixDigitCode() {
        int code = 100000 + secureRandom.nextInt(900000);
        return Integer.toString(code);
    }

    public boolean shouldExposeDevCode() {
        return exposeDevCode;
    }

    public void sendCode(String phoneNumber, String code, String purpose, String channel) {
        String effectiveChannel = (channel == null || channel.isBlank()) ? "WHATSAPP_SMS" : channel;
        log.info("MTANAV OTP dispatch channel={} purpose={} phone={} code={}",
                effectiveChannel, purpose, phoneNumber, exposeDevCode ? code : "******");

        if (webhookUrl != null && !webhookUrl.isBlank()) {
            try {
                RestClient.create()
                        .post()
                        .uri(webhookUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "phoneNumber", phoneNumber,
                                "code", code,
                                "purpose", purpose,
                                "channel", effectiveChannel,
                                "message", "Your CAMPNAV verification code is: " + code
                        ))
                        .retrieve()
                        .toBodilessEntity();
            } catch (Exception ex) {
                log.warn("OTP webhook dispatch failed for {}: {}", phoneNumber, ex.getMessage());
            }
        }
    }
}
