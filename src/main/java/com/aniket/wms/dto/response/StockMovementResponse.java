package com.aniket.wms.dto.response;

import com.aniket.wms.domain.enums.MovementType;

import java.time.Instant;

public record StockMovementResponse(
        Long id,
        Long productId,
        String productSku,
        Long warehouseId,
        String warehouseCode,
        MovementType type,
        int quantity,
        String reason,
        String referenceId,
        Long performedByUserId,
        String performedByName,
        Instant createdAt
) {
}
