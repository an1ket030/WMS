package com.aniket.wms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransferStockRequest(
        @NotNull(message = "Product id is required") @Positive(message = "Product id must be positive")
        Long productId,
        @NotNull(message = "Source warehouse id is required") @Positive(message = "Source warehouse id must be positive")
        Long sourceWarehouseId,
        @NotNull(message = "Target warehouse id is required") @Positive(message = "Target warehouse id must be positive")
        Long targetWarehouseId,
        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be positive")
        Integer quantity,
        @NotBlank(message = "Reason is required") @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason,
        @Size(max = 100, message = "Reference id must not exceed 100 characters")
        String referenceId,
        @NotNull(message = "Performed-by user id is required") @Positive(message = "User id must be positive")
        Long performedByUserId
) {
}
