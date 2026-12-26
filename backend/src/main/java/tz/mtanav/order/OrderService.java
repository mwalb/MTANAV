package tz.mtanav.order;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.business.BusinessSettings;
import tz.mtanav.business.BusinessSettingsRepository;
import tz.mtanav.product.*;
import tz.mtanav.user.User;
import tz.mtanav.user.UserRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final BusinessProductRepository businessProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final BusinessSettingsRepository businessSettingsRepository;

    @Transactional
    public OrderDto createOrder(Long customerId, CreateOrderRequest request) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        Business business = businessRepository.findById(request.getBusinessId())
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + request.getBusinessId()));

        BusinessSettings settings = businessSettingsRepository.findById(business.getId()).orElse(null);
        if (settings != null && settings.isPaused()) {
            throw new IllegalStateException("Cannot create order. The shop is currently paused.");
        }

        Order order = Order.builder()
                .customer(customer)
                .business(business)
                .orderStatus(OrderStatus.PENDING)
                .orderType(request.getOrderType())
                .paymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "Cash on Delivery")
                .deliveryAddress(request.getDeliveryAddress())
                .notes(request.getNotes())
                .totalAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();

        BigDecimal grandTotal = BigDecimal.ZERO;

        for (CreateOrderRequest.CreateOrderItemRequest itemReq : request.getItems()) {
            BusinessProduct bp = businessProductRepository.findById(itemReq.getBusinessProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Business Product not found: " + itemReq.getBusinessProductId()));

            BigDecimal itemUnitPrice = bp.getSalePrice() != null ? bp.getSalePrice() : bp.getPrice();
            String variantName = null;

            if (itemReq.getVariantId() != null) {
                ProductVariant variant = productVariantRepository.findById(itemReq.getVariantId())
                        .orElseThrow(() -> new IllegalArgumentException("Variant not found: " + itemReq.getVariantId()));
                itemUnitPrice = variant.getPrice();
                variantName = variant.getName();
            }

            BigDecimal subtotal = itemUnitPrice.multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            grandTotal = grandTotal.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .businessProductId(bp.getId())
                    .variantId(itemReq.getVariantId())
                    .productName(bp.getProduct().getName())
                    .variantName(variantName)
                    .unitPrice(itemUnitPrice)
                    .quantity(itemReq.getQuantity())
                    .subtotal(subtotal)
                    .build();

            order.getItems().add(orderItem);
        }

        order.setTotalAmount(grandTotal);
        return mapToOrderDto(orderRepository.save(order));
    }

    @Transactional
    public OrderDto recordManualSale(Long ownerId, ManualSaleRequest request) {
        Business business = businessRepository.findById(request.getBusinessId())
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + request.getBusinessId()));
        if (!business.getOwner().getId().equals(ownerId)) {
            throw new AccessDeniedException("You do not own this business");
        }
        User owner = business.getOwner();
        int qty = request.getQuantity() != null && request.getQuantity() > 0 ? request.getQuantity() : 1;
        BigDecimal finalPrice = request.getFinalPrice();
        if (finalPrice == null || finalPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Final sale price must be greater than zero");
        }

        Long bpId = request.getBusinessProductId();
        if (bpId != null) {
            BusinessProduct bp = businessProductRepository.findById(bpId).orElse(null);
            if (bp != null && bp.getBusiness().getId().equals(business.getId())) {
                int currentStock = bp.getAvailableQuantity() != null ? bp.getAvailableQuantity() : 0;
                int nextStock = Math.max(0, currentStock - qty);
                bp.setAvailableQuantity(nextStock);
                if (nextStock == 0) {
                    bp.setAvailabilityStatus(ProductAvailability.OUT_OF_STOCK);
                }
                businessProductRepository.save(bp);
            } else {
                bpId = null;
            }
        }

        Order order = Order.builder()
                .customer(owner)
                .business(business)
                .orderStatus(OrderStatus.COMPLETED)
                .orderType(OrderType.DIRECT_SALE)
                .totalAmount(finalPrice)
                .paymentMethod(request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()
                        ? request.getPaymentMethod()
                        : "Cash / Direct Sale")
                .notes(request.getNotes() != null && !request.getNotes().isBlank()
                        ? request.getNotes()
                        : "Direct / negotiated sale: " + request.getItemName())
                .items(new ArrayList<>())
                .build();

        if (bpId != null) {
            BigDecimal unit = finalPrice.divide(BigDecimal.valueOf(qty), 2, java.math.RoundingMode.HALF_UP);
            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .businessProductId(bpId)
                    .productName(request.getItemName().trim())
                    .unitPrice(unit)
                    .quantity(qty)
                    .subtotal(finalPrice)
                    .build());
        }

        return mapToOrderDto(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getCustomerOrders(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::mapToOrderDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getBusinessOrders(Long requesterId, Long businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));
        if (!business.getOwner().getId().equals(requesterId)) {
            throw new AccessDeniedException("You do not own this business");
        }
        return orderRepository.findByBusinessIdOrderByCreatedAtDesc(businessId).stream()
                .map(this::mapToOrderDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getBusinessOrders(Long businessId) {
        return orderRepository.findByBusinessIdOrderByCreatedAtDesc(businessId).stream()
                .map(this::mapToOrderDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderDto updateOrderStatus(Long requesterId, Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        boolean isOwner = order.getBusiness().getOwner().getId().equals(requesterId);
        boolean isCustomer = order.getCustomer().getId().equals(requesterId);
        if (!isOwner && !(isCustomer && status == OrderStatus.CANCELLED)) {
            throw new AccessDeniedException("You are not allowed to update this order");
        }
        order.setOrderStatus(status);
        return mapToOrderDto(orderRepository.save(order));
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        order.setOrderStatus(status);
        return mapToOrderDto(orderRepository.save(order));
    }

    @Transactional
    public OrderDto cancelOrder(Long requesterId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        boolean isCustomer = order.getCustomer().getId().equals(requesterId);
        boolean isOwner = order.getBusiness().getOwner().getId().equals(requesterId);
        if (!isCustomer && !isOwner) {
            throw new AccessDeniedException("You are not allowed to cancel this order");
        }
        if (order.getOrderStatus() == OrderStatus.COMPLETED || order.getOrderStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("This order can no longer be cancelled");
        }
        order.setOrderStatus(OrderStatus.CANCELLED);
        return mapToOrderDto(orderRepository.save(order));
    }

    public OrderDto mapToOrderDto(Order order) {
        List<OrderItemDto> itemDtos = order.getItems().stream()
                .map(i -> OrderItemDto.builder()
                        .id(i.getId())
                        .businessProductId(i.getBusinessProductId())
                        .variantId(i.getVariantId())
                        .productName(i.getProductName())
                        .variantName(i.getVariantName())
                        .unitPrice(i.getUnitPrice())
                        .quantity(i.getQuantity())
                        .subtotal(i.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        int totalItems = itemDtos.stream().mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 1).sum();
        String summary = itemDtos.isEmpty()
                ? (order.getNotes() != null && !order.getNotes().isBlank() ? order.getNotes() : order.getOrderType().name())
                : itemDtos.stream()
                        .map(i -> (i.getQuantity() != null ? i.getQuantity() : 1) + "x " + i.getProductName())
                        .collect(Collectors.joining(", "));

        return OrderDto.builder()
                .id(order.getId())
                .customerId(order.getCustomer().getId())
                .customerName(order.getCustomer().getFullName())
                .customerPhone(order.getCustomer().getPhoneNumber())
                .businessId(order.getBusiness().getId())
                .businessName(order.getBusiness().getName())
                .businessPhone(order.getBusiness().getPhone())
                .businessLatitude(order.getBusiness().getLatitude())
                .businessLongitude(order.getBusiness().getLongitude())
                .orderStatus(order.getOrderStatus().name())
                .orderType(order.getOrderType().name())
                .totalAmount(order.getTotalAmount())
                .paymentMethod(order.getPaymentMethod())
                .itemCount(totalItems > 0 ? totalItems : 1)
                .itemsSummary(summary)
                .deliveryAddress(order.getDeliveryAddress())
                .notes(order.getNotes())
                .items(itemDtos)
                .createdAt(order.getCreatedAt())
                .build();
    }
}
