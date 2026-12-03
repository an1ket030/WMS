package com.aniket.wms.service;

import com.aniket.wms.domain.entity.InventoryItem;
import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.entity.StockMovement;
import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.domain.enums.MovementType;
import com.aniket.wms.domain.exception.InsufficientStockException;
import com.aniket.wms.domain.exception.ValidationException;
import com.aniket.wms.dto.request.AdjustStockRequest;
import com.aniket.wms.dto.request.ReceiveStockRequest;
import com.aniket.wms.dto.request.TransferStockRequest;
import com.aniket.wms.dto.response.InventoryItemResponse;
import com.aniket.wms.mapper.InventoryMapper;
import com.aniket.wms.mapper.StockMovementMapper;
import com.aniket.wms.repository.InventoryItemRepository;
import com.aniket.wms.repository.ProductRepository;
import com.aniket.wms.repository.StockMovementRepository;
import com.aniket.wms.repository.UserRepository;
import com.aniket.wms.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryItemRepository inventoryItems;
    @Mock private ProductRepository products;
    @Mock private WarehouseRepository warehouses;
    @Mock private UserRepository users;
    @Mock private StockMovementRepository movements;
    @Mock private InventoryMapper inventoryMapper;
    @Mock private StockMovementMapper movementMapper;
    @InjectMocks private InventoryService inventoryService;

    @Test
    void shouldReceiveStockAndWriteInboundMovement() {
        Product product = product(1L);
        Warehouse warehouse = warehouse(2L);
        User user = user(3L);
        InventoryItem item = org.mockito.Mockito.mock(InventoryItem.class);
        when(products.findById(1L)).thenReturn(Optional.of(product));
        when(warehouses.findById(2L)).thenReturn(Optional.of(warehouse));
        when(users.findById(3L)).thenReturn(Optional.of(user));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(item));
        when(inventoryItems.save(item)).thenReturn(item);
        when(inventoryMapper.toResponse(item)).thenReturn(null);

        inventoryService.receive(new ReceiveStockRequest(1L, 2L, 8, "Restock", "PO-1", 3L));

        verify(item).receive(8);
        verify(movements).save(org.mockito.ArgumentMatchers.argThat(movement ->
                movement.getType() == MovementType.INBOUND && movement.getQuantity() == 8));
    }

    @Test
    void shouldRejectZeroAdjustmentBeforeLoadingEntities() {
        AdjustStockRequest request = new AdjustStockRequest(1L, 2L, 0, "Count correction", null, 3L);

        assertThrows(ValidationException.class, () -> inventoryService.adjust(request));
        verify(products, never()).findById(any());
        verify(movements, never()).save(any(StockMovement.class));
    }

    @Test
    void shouldNotWriteMovementsWhenTransferHasInsufficientStock() {
        Product product = product(1L);
        Warehouse sourceWarehouse = warehouse(2L);
        Warehouse targetWarehouse = warehouse(4L);
        User user = user(3L);
        InventoryItem source = org.mockito.Mockito.mock(InventoryItem.class);
        InventoryItem target = org.mockito.Mockito.mock(InventoryItem.class);
        when(products.findById(1L)).thenReturn(Optional.of(product));
        when(warehouses.findById(2L)).thenReturn(Optional.of(sourceWarehouse));
        when(warehouses.findById(4L)).thenReturn(Optional.of(targetWarehouse));
        when(users.findById(3L)).thenReturn(Optional.of(user));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(source));
        when(inventoryItems.findForUpdate(1L, 4L)).thenReturn(Optional.of(target));
        when(source.getWarehouse()).thenReturn(sourceWarehouse);
        when(target.getWarehouse()).thenReturn(targetWarehouse);
        org.mockito.Mockito.doThrow(new InsufficientStockException("Not enough stock"))
                .when(source).outbound(5);

        TransferStockRequest request = new TransferStockRequest(1L, 2L, 4L, 5, "Move stock", "TR-1", 3L);
        assertThrows(InsufficientStockException.class, () -> inventoryService.transfer(request));
        verify(target, never()).receive(5);
        verify(movements, never()).save(any(StockMovement.class));
    }

    @Test
    void shouldRecordBothSidesOfSuccessfulTransfer() {
        Product product = product(1L);
        Warehouse sourceWarehouse = warehouse(2L);
        Warehouse targetWarehouse = warehouse(4L);
        User user = user(3L);
        InventoryItem source = org.mockito.Mockito.mock(InventoryItem.class);
        InventoryItem target = org.mockito.Mockito.mock(InventoryItem.class);
        when(products.findById(1L)).thenReturn(Optional.of(product));
        when(warehouses.findById(2L)).thenReturn(Optional.of(sourceWarehouse));
        when(warehouses.findById(4L)).thenReturn(Optional.of(targetWarehouse));
        when(users.findById(3L)).thenReturn(Optional.of(user));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(source));
        when(inventoryItems.findForUpdate(1L, 4L)).thenReturn(Optional.of(target));
        when(source.getWarehouse()).thenReturn(sourceWarehouse);
        when(target.getWarehouse()).thenReturn(targetWarehouse);
        when(inventoryItems.save(any(InventoryItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        inventoryService.transfer(new TransferStockRequest(1L, 2L, 4L, 5, "Rebalance", "TR-2", 3L));

        verify(source).outbound(5);
        verify(target).receive(5);
        verify(movements).save(org.mockito.ArgumentMatchers.argThat(movement ->
                movement.getType() == MovementType.TRANSFER_OUT && movement.getQuantity() == -5));
        verify(movements).save(org.mockito.ArgumentMatchers.argThat(movement ->
                movement.getType() == MovementType.TRANSFER_IN && movement.getQuantity() == 5));
    }

    private Product product(Long id) {
        Product product = org.mockito.Mockito.mock(Product.class);
        when(product.getId()).thenReturn(id);
        when(product.isActive()).thenReturn(true);
        return product;
    }

    private Warehouse warehouse(Long id) {
        Warehouse warehouse = org.mockito.Mockito.mock(Warehouse.class);
        when(warehouse.getId()).thenReturn(id);
        when(warehouse.isActive()).thenReturn(true);
        return warehouse;
    }

    private User user(Long id) {
        User user = org.mockito.Mockito.mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.isActive()).thenReturn(true);
        return user;
    }
}
