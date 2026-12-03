package com.aniket.wms.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank(message = "SKU is required")
        @Size(max = 64, message = "SKU must not exceed 64 characters")
        @Schema(example = "SKU-NEW-001") String sku,

        @NotBlank(message = "Product name is required")
        @Size(max = 160, message = "Product name must not exceed 160 characters")
        @Schema(example = "Warehouse Scanner") String name,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        @Schema(example = "Handheld barcode scanner") String description,

        @NotBlank(message = "Category is required")
        @Size(max = 80, message = "Category must not exceed 80 characters")
        @Schema(example = "Equipment") String category,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.01", message = "Unit price must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "Unit price must have at most 10 integer digits and 2 decimal places")
        @Schema(example = "249.99") BigDecimal unitPrice,

        @NotNull(message = "Reorder level is required")
        @PositiveOrZero(message = "Reorder level must be zero or greater")
        @Schema(example = "5") Integer reorderLevel
) {
}
