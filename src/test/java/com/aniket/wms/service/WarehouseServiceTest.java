package com.aniket.wms.service;

import com.aniket.wms.domain.exception.DuplicateResourceException;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.dto.request.CreateWarehouseRequest;
import com.aniket.wms.mapper.InventoryMapper;
import com.aniket.wms.mapper.WarehouseMapper;
import com.aniket.wms.repository.InventoryItemRepository;
import com.aniket.wms.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WarehouseServiceTest {

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private InventoryItemRepository inventoryItemRepository;

    @Mock
    private WarehouseMapper warehouseMapper;

    @Mock
    private InventoryMapper inventoryMapper;

    @InjectMocks
    private WarehouseService warehouseService;

    @Test
    void shouldRejectDuplicateWarehouseCode() {
        when(warehouseRepository.existsByCodeIgnoreCase("WH-1")).thenReturn(true);
        CreateWarehouseRequest request = new CreateWarehouseRequest(" wh-1 ", "Warehouse", "City", 100);

        assertThrows(DuplicateResourceException.class, () -> warehouseService.createWarehouse(request));
        verify(warehouseRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldReportMissingWarehouseWhenReadingInventory() {
        when(warehouseRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> warehouseService.getWarehouseInventory(99L, org.springframework.data.domain.PageRequest.of(0, 20)));
        verify(inventoryItemRepository, never()).findByWarehouseId(
                org.mockito.ArgumentMatchers.eq(99L), org.mockito.ArgumentMatchers.any()
        );
    }
}
