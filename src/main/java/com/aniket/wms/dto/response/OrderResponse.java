package com.aniket.wms.dto.response;

import com.aniket.wms.domain.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNumber,
        String customerName,
        String customerEmail,
        OrderStatus status,
        Long warehouseId,
        String warehouseCode,
        String warehouseName,
        Long createdByUserId,
        String createdByName,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant updatedAt
) {
}
