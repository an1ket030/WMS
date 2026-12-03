package com.aniket.wms.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal unitPrice,
        Integer reorderLevel,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
