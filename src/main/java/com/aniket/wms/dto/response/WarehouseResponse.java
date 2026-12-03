package com.aniket.wms.dto.response;

import java.time.Instant;

public record WarehouseResponse(
        Long id,
        String code,
        String name,
        String location,
        Integer capacity,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
