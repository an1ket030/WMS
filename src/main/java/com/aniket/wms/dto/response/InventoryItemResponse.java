package com.aniket.wms.dto.response;

import java.time.Instant;

public record InventoryItemResponse(
        Long id,
        Long productId,
        String productSku,
        String productName,
        String productCategory,
        Long warehouseId,
        String warehouseCode,
        String warehouseName,
        int quantityOnHand,
        int quantityReserved,
        int availableQuantity,
        Integer reorderLevel,
        Instant updatedAt
) {
}
