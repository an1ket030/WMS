package com.aniket.wms.mapper;

import com.aniket.wms.domain.entity.StockMovement;
import com.aniket.wms.dto.response.StockMovementResponse;
import org.springframework.stereotype.Component;

@Component
public class StockMovementMapper {

    public StockMovementResponse toResponse(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getProduct().getId(),
                movement.getProduct().getSku(),
                movement.getWarehouse().getId(),
                movement.getWarehouse().getCode(),
                movement.getType(),
                movement.getQuantity(),
                movement.getReason(),
                movement.getReferenceId(),
                movement.getPerformedBy().getId(),
                movement.getPerformedBy().getName(),
                movement.getCreatedAt()
        );
    }
}
