package com.aniket.wms.dto.response;

public record TransferResponse(
        InventoryItemResponse sourceInventory,
        InventoryItemResponse targetInventory
) {
}
