package com.aniket.wms.mapper;

import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.dto.request.CreateWarehouseRequest;
import com.aniket.wms.dto.response.WarehouseResponse;
import org.springframework.stereotype.Component;

@Component
public class WarehouseMapper {

    public Warehouse toEntity(CreateWarehouseRequest request) {
        return new Warehouse(
                request.code(),
                request.name(),
                request.location(),
                request.capacity()
        );
    }

    public WarehouseResponse toResponse(Warehouse warehouse) {
        return new WarehouseResponse(
                warehouse.getId(),
                warehouse.getCode(),
                warehouse.getName(),
                warehouse.getLocation(),
                warehouse.getCapacity(),
                warehouse.isActive(),
                warehouse.getCreatedAt(),
                warehouse.getUpdatedAt()
        );
    }
}
