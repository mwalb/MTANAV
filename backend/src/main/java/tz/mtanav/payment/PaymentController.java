package tz.mtanav.payment;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tz.mtanav.common.ApiResponse;
import tz.mtanav.security.UserPrincipal;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentGateway paymentGateway;
    private final PaymentRepository paymentRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PaymentDto>>> getMyPayments(@AuthenticationPrincipal UserPrincipal user) {
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Authentication required"));
        }
        List<PaymentDto> list = paymentRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(p -> PaymentDto.builder()
                        .id(p.getId())
                        .orderId(p.getOrder() != null ? p.getOrder().getId() : null)
                        .bookingId(p.getBooking() != null ? p.getBooking().getId() : null)
                        .userId(p.getUser().getId())
                        .amount(p.getAmount())
                        .paymentMethod(p.getPaymentMethod().name())
                        .paymentStatus(p.getPaymentStatus().name())
                        .transactionReference(p.getTransactionReference())
                        .createdAt(p.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @PostMapping("/process")
    public ResponseEntity<ApiResponse<PaymentDto>> processPayment(
            @AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody ProcessPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(paymentGateway.processPayment(user.getId(), request), "Payment processed successfully"));
    }
}
