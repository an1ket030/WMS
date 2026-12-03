package com.aniket.wms.domain;

import com.aniket.wms.domain.entity.InventoryItem;
import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.domain.exception.InsufficientStockException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InventoryItemTest {

    @Test
    void shouldKeepAvailableStockEqualToOnHandMinusReserved() {
        InventoryItem item = new InventoryItem(product(), warehouse());
        item.receive(10);
        item.reserve(6);

        assertEquals(10, item.getQuantityOnHand());
        assertEquals(6, item.getQuantityReserved());
        assertEquals(4, item.getAvailableQuantity());
    }

    @Test
    void shouldRejectOutboundWhenItWouldConsumeReservedStock() {
        InventoryItem item = new InventoryItem(product(), warehouse());
        item.receive(10);
        item.reserve(6);

        assertThrows(InsufficientStockException.class, () -> item.outbound(5));
        assertEquals(10, item.getQuantityOnHand());
        assertEquals(6, item.getQuantityReserved());
    }

    @Test
    void shouldRejectAdjustmentBelowReservedQuantity() {
        InventoryItem item = new InventoryItem(product(), warehouse());
        item.receive(10);
        item.reserve(6);

        assertThrows(InsufficientStockException.class, () -> item.adjust(-5));
        assertEquals(10, item.getQuantityOnHand());
    }

    private Product product() {
        return new Product("SKU-TEST", "Test product", null, "Testing", new BigDecimal("5.00"), 2);
    }

    private Warehouse warehouse() {
        return new Warehouse("WH-TEST", "Test warehouse", "Test location", 100);
    }
}
