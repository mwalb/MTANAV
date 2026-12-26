package tz.mtanav.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpsertBusinessProductRequest {
    @NotBlank(message = "Product name is required")
    private String name;

    @NotNull(message = "Price is required")
    private BigDecimal price;

    private BigDecimal salePrice;
    private boolean isNegotiable;
    private String category;
    private String subcategory;
    private Integer availableQuantity;
    private String unit;
    private BigDecimal deliveryFee;
    private String description;
    private String imageUrl;
    private String availabilityStatus;
}
