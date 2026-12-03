package com.aniket.wms.service;

import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.domain.exception.DuplicateResourceException;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.dto.request.CreateWarehouseRequest;
import com.aniket.wms.dto.request.UpdateWarehouseRequest;
import com.aniket.wms.dto.response.InventoryItemResponse;
import com.aniket.wms.dto.response.PagedResponse;
import com.aniket.wms.dto.response.WarehouseResponse;
import com.aniket.wms.mapper.InventoryMapper;
import com.aniket.wms.mapper.WarehouseMapper;
import com.aniket.wms.repository.InventoryItemRepository;
import com.aniket.wms.repository.WarehouseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WarehouseService {

    private final WarehouseRepository warehouses;
    private final InventoryItemRepository inventoryItems;
    private final WarehouseMapper warehouseMapper;
    private final InventoryMapper inventoryMapper;

    public WarehouseService(
            WarehouseRepository warehouses,
            InventoryItemRepository inventoryItems,
            WarehouseMapper warehouseMapper,
            InventoryMapper inventoryMapper
    ) {
        this.warehouses = warehouses;
        this.inventoryItems = inventoryItems;
        this.warehouseMapper = warehouseMapper;
        this.inventoryMapper = inventoryMapper;
    }

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (warehouses.existsByCodeIgnoreCase(normalizedCode)) {
            throw new DuplicateResourceException("A warehouse with code '" + normalizedCode + "' already exists");
        }
        Warehouse saved = warehouses.save(warehouseMapper.toEntity(request));
        return warehouseMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> getAllWarehouses() {
        return warehouses.findAll(Sort.by("code"))
                .stream()
                .map(warehouseMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouseById(Long id) {
        return warehouseMapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public WarehouseResponse updateWarehouse(Long id, UpdateWarehouseRequest request) {
        Warehouse target = getOrThrow(id);
        target.updateDetails(request.name(), request.location(), request.capacity(), request.active());
        return warehouseMapper.toResponse(warehouses.save(target));
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryItemResponse> getWarehouseInventory(Long id, Pageable pageable) {
        if (!warehouses.existsById(id)) {
            throw new ResourceNotFoundException("Warehouse not found for id: " + id);
        }
        Page<InventoryItemResponse> page = inventoryItems
                .findByWarehouseId(id, pageable)
                .map(inventoryMapper::toResponse);
        return PagedResponse.from(page);
    }

    private Warehouse getOrThrow(Long id) {
        return warehouses.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found for id: " + id));
    }
}
