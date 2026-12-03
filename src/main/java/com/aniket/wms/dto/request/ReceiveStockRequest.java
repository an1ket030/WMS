package com.aniket.wms.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record ReceiveStockRequest(
        @NotNull(message = "Product id is required") @Positive(message = "Product id must be positive")
        @Schema(example = "1") Long productId,
        @NotNull(message = "Warehouse id is required") @Positive(message = "Warehouse id must be positive")
        @Schema(example = "1") Long warehouseId,
        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be positive")
        @Schema(example = "12") Integer quantity,
        @Size(max = 500, message = "Reason must not exceed 500 characters")
        @Schema(example = "Initial replenishment") String reason,
        @Size(max = 100, message = "Reference id must not exceed 100 characters")
        @Schema(example = "PO-10042") String referenceId
) {
}
