package com.aniket.wms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "Order number is required")
        @Size(max = 50, message = "Order number must not exceed 50 characters")
        @Schema(example = "ORD-2026-1001") String orderNumber,
        @NotBlank(message = "Customer name is required")
        @Size(max = 150, message = "Customer name must not exceed 150 characters")
        @Schema(example = "Northwind Traders") String customerName,
        @NotBlank(message = "Customer email is required")
        @Email(message = "Customer email must be valid")
        @Size(max = 180, message = "Customer email must not exceed 180 characters")
        @Schema(example = "orders@northwind.example") String customerEmail,
        @NotNull(message = "Warehouse id is required") @Positive(message = "Warehouse id must be positive")
        @Schema(example = "1") Long warehouseId,
        @NotEmpty(message = "An order must contain at least one item")
        @Size(max = 100, message = "An order cannot contain more than 100 lines")
        @Schema(description = "Products and quantities in this order") List<@Valid CreateOrderItemRequest> items
) {
}
