package tz.mtanav.earning;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tz.mtanav.common.ApiResponse;
import tz.mtanav.security.UserPrincipal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/earn")
public class EarnController {

    private final EarnService earnService;

    public EarnController(EarnService earnService) {
        this.earnService = earnService;
    }

    private Long getUserId(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getId();
        }
        return null;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(Authentication authentication) {
        Long userId = getUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Authentication required to access earning dashboard"));
        }
        BigDecimal availableBalance = earnService.getAvailableBalance(userId);
        BigDecimal pendingEarnings = earnService.getPendingEarnings(userId);
        BigDecimal reversed = earnService.getReversedEarnings(userId);
        List<ReferralLink> links = earnService.getReferralLinks(userId);
        List<Commission> commissions = earnService.getCommissions(userId);

        int totalClicks = links.stream().mapToInt(l -> l.getClicksCount() != null ? l.getClicksCount() : 0).sum();
        int totalConversions = links.stream().mapToInt(l -> l.getConversionsCount() != null ? l.getConversionsCount() : 0).sum();
        String conversionRate = totalClicks == 0
                ? "0%"
                : BigDecimal.valueOf(totalConversions * 100.0 / totalClicks)
                        .setScale(1, RoundingMode.HALF_UP) + "%";

        Map<String, Object> data = new HashMap<>();
        data.put("availableBalance", availableBalance);
        data.put("pendingEarnings", pendingEarnings);
        data.put("totalEarned", availableBalance.add(pendingEarnings));
        data.put("reversedCommissions", reversed);
        data.put("referralLinks", links);
        data.put("commissions", commissions);
        data.put("conversionRate", conversionRate);

        return ResponseEntity.ok(ApiResponse.success(data, "Earn dashboard retrieved successfully"));
    }

    @GetMapping("/links")
    public ResponseEntity<ApiResponse<List<ReferralLink>>> getLinks(Authentication authentication) {
        Long userId = getUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Authentication required"));
        }
        return ResponseEntity.ok(ApiResponse.success(earnService.getReferralLinks(userId), "Referral links retrieved"));
    }

    @PostMapping("/links")
    public ResponseEntity<ApiResponse<ReferralLink>> createLink(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long targetId,
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Authentication required"));
        }
        ReferralLink link = earnService.createReferralLink(userId, targetType, targetId);
        return ResponseEntity.ok(ApiResponse.success(link, "Referral link created successfully"));
    }

    @GetMapping("/commissions")
    public ResponseEntity<ApiResponse<List<Commission>>> getCommissions(Authentication authentication) {
        Long userId = getUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Authentication required"));
        }
        return ResponseEntity.ok(ApiResponse.success(earnService.getCommissions(userId), "Commissions retrieved"));
    }
}
