package tz.mtanav.business;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "business_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessSettings {

    @Id
    @Column(name = "business_id")
    private Long businessId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "business_id")
    private Business business;

    @Column(name = "auto_confirm_orders", nullable = false)
    @Builder.Default
    private boolean autoConfirmOrders = true;

    @Column(name = "whatsapp_notifications", nullable = false)
    @Builder.Default
    private boolean whatsappNotifications = true;

    @Column(name = "default_negotiable", nullable = false)
    @Builder.Default
    private boolean defaultNegotiable = false;

    @Column(name = "low_stock_threshold", nullable = false)
    @Builder.Default
    private int lowStockThreshold = 5;

    @Column(name = "auto_out_of_stock", nullable = false)
    @Builder.Default
    private boolean autoOutOfStock = true;

    @Column(name = "accepted_payment_methods", nullable = false)
    @Builder.Default
    private String acceptedPaymentMethods = "Cash on Delivery / Store Pickup";

    @Column(name = "merchant_payment_number", length = 100)
    private String merchantPaymentNumber;

    @Column(name = "delivery_pricing_rule", nullable = false, length = 50)
    @Builder.Default
    private String deliveryPricingRule = "Calculated / Negotiated via WhatsApp";

    @Column(name = "delivery_flat_fee")
    private Double deliveryFlatFee;

    @Column(name = "is_paused", nullable = false)
    @Builder.Default
    private boolean isPaused = false;

    @Column(name = "pause_note")
    private String pauseNote;

    @Column(name = "display_language", nullable = false, length = 50)
    @Builder.Default
    private String displayLanguage = "English";

    @Column(name = "data_saver_mode", nullable = false)
    @Builder.Default
    private boolean dataSaverMode = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
