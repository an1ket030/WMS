package com.aniket.wms.mapper;

import com.aniket.wms.domain.entity.InventoryItem;
import com.aniket.wms.dto.response.InventoryItemResponse;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapper {

    public InventoryItemResponse toResponse(InventoryItem item) {
        return new InventoryItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getProduct().getCategory(),
                item.getWarehouse().getId(),
                item.getWarehouse().getCode(),
                item.getWarehouse().getName(),
                item.getQuantityOnHand(),
                item.getQuantityReserved(),
                item.getAvailableQuantity(),
                item.getProduct().getReorderLevel(),
                item.getUpdatedAt()
        );
    }
}
