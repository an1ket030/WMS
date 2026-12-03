package com.aniket.wms.controller;

import com.aniket.wms.domain.enums.MovementType;
import com.aniket.wms.dto.request.AdjustStockRequest;
import com.aniket.wms.dto.request.ReceiveStockRequest;
import com.aniket.wms.dto.request.TransferStockRequest;
import com.aniket.wms.dto.response.InventoryItemResponse;
import com.aniket.wms.dto.response.PagedResponse;
import com.aniket.wms.dto.response.StockMovementResponse;
import com.aniket.wms.dto.response.TransferResponse;
import com.aniket.wms.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.aniket.wms.security.WmsUserDetails;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.util.List;

@RestController
@SecurityRequirement(name = "bearerAuth")
@Validated
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/receive")
    @Operation(summary = "Receive stock into a warehouse")
    @ResponseStatus(HttpStatus.OK)
    public InventoryItemResponse receive(
            @Valid @RequestBody ReceiveStockRequest request,
            @AuthenticationPrincipal WmsUserDetails principal
    ) {
        return inventoryService.receive(request, principal.getUser().getId());
    }

    @PostMapping("/adjust")
    @Operation(summary = "Adjust stock with a reason")
    public InventoryItemResponse adjust(
            @Valid @RequestBody AdjustStockRequest request,
            @AuthenticationPrincipal WmsUserDetails principal
    ) {
        return inventoryService.adjust(request, principal.getUser().getId());
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer stock between warehouses")
    public TransferResponse transfer(
            @Valid @RequestBody TransferStockRequest request,
            @AuthenticationPrincipal WmsUserDetails principal
    ) {
        return inventoryService.transfer(request, principal.getUser().getId());
    }

    @GetMapping("/search")
    public PagedResponse<InventoryItemResponse> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) @Positive Long warehouseId,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "product.sku") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        Pageable pageable = createPageable(page, size, sortBy, direction,
                List.of("id", "product.sku", "product.name", "warehouse.code", "quantityOnHand", "quantityReserved", "updatedAt"));
        return inventoryService.search(query, warehouseId, category, pageable);
    }

    @GetMapping("/low-stock")
    public List<InventoryItemResponse> lowStock(@RequestParam(required = false) @Positive Long warehouseId) {
        return inventoryService.findLowStock(warehouseId);
    }

    @GetMapping("/movements")
    public PagedResponse<StockMovementResponse> movements(
            @RequestParam(required = false) @Positive Long productId,
            @RequestParam(required = false) @Positive Long warehouseId,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        Pageable pageable = createPageable(page, size, sortBy, direction, List.of("id", "createdAt", "type", "quantity"));
        return inventoryService.getMovements(productId, warehouseId, type, from, to, pageable);
    }

    private Pageable createPageable(int page, int size, String sortBy, String direction, List<String> allowedSortFields) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        if (!allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException("Unsupported inventory sort field: " + sortBy);
        }
        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        return PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
    }
}
