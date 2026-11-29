package tz.mtanav.business;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessSettingsDto {
    private Long businessId;
    private boolean autoConfirmOrders;
    private boolean whatsappNotifications;
    private boolean defaultNegotiable;
    private int lowStockThreshold;
    private boolean autoOutOfStock;
    private String acceptedPaymentMethods;
    private String merchantPaymentNumber;
    private String deliveryPricingRule;
    private Double deliveryFlatFee;
    private boolean isPaused;
    private String pauseNote;
    private String displayLanguage;
    private boolean dataSaverMode;
}
