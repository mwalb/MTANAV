package tz.mtanav.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpsertBusinessServiceRequest {
    @NotBlank(message = "Service name is required")
    private String name;

    @NotNull(message = "Price is required")
    private BigDecimal price;

    private boolean isNegotiable;
    private String category;
    private String subcategory;
    private Integer durationMinutes;
    private String description;
    private String imageUrl;
    private Boolean available;
}
