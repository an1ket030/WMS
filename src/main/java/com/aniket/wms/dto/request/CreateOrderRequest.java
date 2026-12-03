package com.aniket.wms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "Order number is required")
        @Size(max = 50, message = "Order number must not exceed 50 characters")
        String orderNumber,
        @NotBlank(message = "Customer name is required")
        @Size(max = 150, message = "Customer name must not exceed 150 characters")
        String customerName,
        @NotBlank(message = "Customer email is required")
        @Email(message = "Customer email must be valid")
        @Size(max = 180, message = "Customer email must not exceed 180 characters")
        String customerEmail,
        @NotNull(message = "Warehouse id is required") @Positive(message = "Warehouse id must be positive")
        Long warehouseId,
        @NotNull(message = "Created-by user id is required") @Positive(message = "User id must be positive")
        Long createdByUserId,
        @NotEmpty(message = "An order must contain at least one item")
        @Size(max = 100, message = "An order cannot contain more than 100 lines")
        List<@Valid CreateOrderItemRequest> items
) {
}
