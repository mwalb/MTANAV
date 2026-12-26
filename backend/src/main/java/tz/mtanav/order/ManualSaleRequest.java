package tz.mtanav.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ManualSaleRequest {
    @NotNull(message = "Business ID is required")
    private Long businessId;

    private Long businessProductId;
    private Long businessServiceId;

    @NotBlank(message = "Item name is required")
    private String itemName;

    @NotNull(message = "Final price is required")
    private BigDecimal finalPrice;

    private Integer quantity;
    private String paymentMethod;
    private String notes;
}
