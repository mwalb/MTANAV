package tz.mtanav.order;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderDto {
    private Long id;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private Long businessId;
    private String businessName;
    private String businessPhone;
    private Double businessLatitude;
    private Double businessLongitude;
    private String orderStatus;
    private String orderType;
    private BigDecimal totalAmount;
    private String paymentMethod;
    private Integer itemCount;
    private String itemsSummary;
    private String deliveryAddress;
    private String notes;
    private List<OrderItemDto> items;
    private LocalDateTime createdAt;
}
