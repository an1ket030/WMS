package com.aniket.wms.dto.response;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long productId,
        String sku,
        String productName,
        Integer quantity,
        BigDecimal unitPriceAtOrderTime,
        BigDecimal lineTotal
) {
}
