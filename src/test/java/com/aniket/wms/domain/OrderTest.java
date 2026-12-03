package com.aniket.wms.domain;

import com.aniket.wms.domain.entity.Order;
import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.domain.enums.OrderStatus;
import com.aniket.wms.domain.enums.Role;
import com.aniket.wms.domain.exception.InvalidOrderStateException;
import com.aniket.wms.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    @Test
    void shouldRequireAtLeastOneItemBeforeConfirmation() {
        Order order = order();

        assertThrows(ValidationException.class, order::confirm);
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @Test
    void shouldAllowTheCompleteOrderWorkflow() {
        Order order = order();
        order.addItem(product(), 2);

        order.confirm();
        order.startPicking();
        order.ship();
        order.deliver();

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(new BigDecimal("20.00"), order.getTotalAmount());
    }

    @Test
    void shouldRejectCancellationAfterPickingHasStarted() {
        Order order = order();
        order.addItem(product(), 1);
        order.confirm();
        order.startPicking();

        assertThrows(InvalidOrderStateException.class, order::cancel);
        assertEquals(OrderStatus.PICKING, order.getStatus());
    }

    private Order order() {
        return new Order("ORDER-TEST", "Test Customer", "customer@example.com", warehouse(),
                new User("Test User", "test@example.com", "hash", Role.STAFF));
    }

    private Product product() {
        return new Product("SKU-TEST", "Test product", null, "Testing", new BigDecimal("10.00"), 1);
    }

    private Warehouse warehouse() {
        return new Warehouse("WH-TEST", "Test warehouse", "Test location", 100);
    }
}
