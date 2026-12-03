package com.aniket.wms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdjustStockRequest(
        @NotNull(message = "Product id is required") @Positive(message = "Product id must be positive")
        Long productId,
        @NotNull(message = "Warehouse id is required") @Positive(message = "Warehouse id must be positive")
        Long warehouseId,
        @NotNull(message = "Quantity adjustment is required")
        Integer quantityDelta,
        @NotBlank(message = "Reason is required") @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason,
        @Size(max = 100, message = "Reference id must not exceed 100 characters")
        String referenceId,
        @NotNull(message = "Performed-by user id is required") @Positive(message = "User id must be positive")
        Long performedByUserId
) {
}
