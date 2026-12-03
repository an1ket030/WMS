package com.aniket.wms.service;

import com.aniket.wms.domain.entity.InventoryItem;
import com.aniket.wms.domain.entity.Order;
import com.aniket.wms.domain.entity.OrderItem;
import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.entity.StockMovement;
import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.domain.enums.MovementType;
import com.aniket.wms.domain.enums.OrderStatus;
import com.aniket.wms.domain.exception.InsufficientStockException;
import com.aniket.wms.domain.exception.InvalidOrderStateException;
import com.aniket.wms.mapper.OrderMapper;
import com.aniket.wms.repository.InventoryItemRepository;
import com.aniket.wms.repository.OrderRepository;
import com.aniket.wms.repository.ProductRepository;
import com.aniket.wms.repository.StockMovementRepository;
import com.aniket.wms.repository.UserRepository;
import com.aniket.wms.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orders;
    @Mock private ProductRepository products;
    @Mock private WarehouseRepository warehouses;
    @Mock private UserRepository users;
    @Mock private InventoryItemRepository inventoryItems;
    @Mock private StockMovementRepository movements;
    @Mock private OrderMapper orderMapper;
    @InjectMocks private OrderService orderService;

    @Test
    void shouldReserveStockAndWriteReservationMovementOnConfirmation() {
        Order order = order(OrderStatus.CREATED);
        InventoryItem stock = org.mockito.Mockito.mock(InventoryItem.class);
        when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(stock));

        orderService.confirm(10L, 3L);

        verify(stock).reserve(2);
        verify(order).confirm();
        verify(movements).save(org.mockito.ArgumentMatchers.argThat(movement ->
                movement.getType() == MovementType.RESERVATION && movement.getQuantity() == 2));
    }

    @Test
    void shouldNotConfirmOrWriteMovementsWhenStockIsInsufficient() {
        Order order = order(OrderStatus.CREATED);
        InventoryItem stock = org.mockito.Mockito.mock(InventoryItem.class);
        when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(stock));
        doThrow(new InsufficientStockException("Insufficient stock")).when(stock).reserve(2);

        assertThrows(InsufficientStockException.class, () -> orderService.confirm(10L, 3L));
        verify(order, never()).confirm();
        verify(inventoryItems, never()).saveAll(any());
        verify(movements, never()).save(any(StockMovement.class));
    }

    @Test
    void shouldNotSaveAnyReservationsWhenLaterOrderLineCannotBeReserved() {
        Product firstProduct = org.mockito.Mockito.mock(Product.class);
        Product secondProduct = org.mockito.Mockito.mock(Product.class);
        when(firstProduct.getId()).thenReturn(1L);
        when(secondProduct.getId()).thenReturn(2L);
        OrderItem firstLine = line(firstProduct);
        OrderItem secondLine = line(secondProduct);
        Warehouse warehouse = org.mockito.Mockito.mock(Warehouse.class);
        when(warehouse.getId()).thenReturn(5L);
        Order order = org.mockito.Mockito.mock(Order.class);
        when(order.getStatus()).thenReturn(OrderStatus.CREATED);
        when(order.getItems()).thenReturn(List.of(firstLine, secondLine));
        when(order.getWarehouse()).thenReturn(warehouse);
        stubActor();
        when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        InventoryItem firstStock = org.mockito.Mockito.mock(InventoryItem.class);
        InventoryItem secondStock = org.mockito.Mockito.mock(InventoryItem.class);
        when(inventoryItems.findForUpdate(1L, 5L)).thenReturn(Optional.of(firstStock));
        when(inventoryItems.findForUpdate(2L, 5L)).thenReturn(Optional.of(secondStock));
        doThrow(new InsufficientStockException("Second item is out of stock"))
                .when(secondStock).reserve(2);

        assertThrows(InsufficientStockException.class, () -> orderService.confirm(10L, 3L));
        verify(firstStock).reserve(2);
        verify(order, never()).confirm();
        verify(inventoryItems, never()).saveAll(any());
        verify(movements, never()).save(any(StockMovement.class));
    }

    @Test
    void shouldReleaseReservationWhenConfirmedOrderIsCancelled() {
        Order order = order(OrderStatus.CONFIRMED);
        InventoryItem stock = org.mockito.Mockito.mock(InventoryItem.class);
        when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(stock));

        orderService.cancel(10L, 3L);

        verify(stock).release(2);
        verify(order).cancel();
        verify(movements).save(org.mockito.ArgumentMatchers.argThat(movement ->
                movement.getType() == MovementType.RELEASE && movement.getQuantity() == 2));
    }

    @Test
    void shouldDeductReservedStockWhenOrderShips() {
        Order order = order(OrderStatus.PICKING);
        InventoryItem stock = org.mockito.Mockito.mock(InventoryItem.class);
        when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        when(inventoryItems.findForUpdate(1L, 2L)).thenReturn(Optional.of(stock));

        orderService.ship(10L, 3L);

        verify(stock).deduct(2);
        verify(order).ship();
        verify(movements).save(org.mockito.ArgumentMatchers.argThat(movement ->
                movement.getType() == MovementType.OUTBOUND && movement.getQuantity() == -2));
    }

    @Test
    void shouldRejectInvalidTransitionBeforeChangingStock() {
        Order order = order(OrderStatus.CREATED);
        when(orders.findByIdForUpdate(10L)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderStateException.class, () -> orderService.ship(10L, 3L));
        verify(inventoryItems, never()).findForUpdate(any(), any());
        verify(movements, never()).save(any(StockMovement.class));
    }

    private Order order(OrderStatus status) {
        Product product = org.mockito.Mockito.mock(Product.class);
        org.mockito.Mockito.lenient().when(product.getId()).thenReturn(1L);
        OrderItem item = org.mockito.Mockito.mock(OrderItem.class);
        org.mockito.Mockito.lenient().when(item.getProduct()).thenReturn(product);
        org.mockito.Mockito.lenient().when(item.getQuantity()).thenReturn(2);
        Warehouse warehouse = org.mockito.Mockito.mock(Warehouse.class);
        org.mockito.Mockito.lenient().when(warehouse.getId()).thenReturn(2L);
        User creator = org.mockito.Mockito.mock(User.class);
        Order order = org.mockito.Mockito.mock(Order.class);
        org.mockito.Mockito.lenient().when(order.getStatus()).thenReturn(status);
        org.mockito.Mockito.lenient().when(order.getItems()).thenReturn(List.of(item));
        org.mockito.Mockito.lenient().when(order.getWarehouse()).thenReturn(warehouse);
        org.mockito.Mockito.lenient().when(order.getCreatedBy()).thenReturn(creator);
        org.mockito.Mockito.lenient().when(order.getOrderNumber()).thenReturn("ORDER-10");
        stubActor();
        return order;
    }

    private void stubActor() {
        User actor = org.mockito.Mockito.mock(User.class);
        org.mockito.Mockito.lenient().when(actor.isActive()).thenReturn(true);
        org.mockito.Mockito.lenient().when(users.findById(3L)).thenReturn(Optional.of(actor));
    }

    private OrderItem line(Product product) {
        OrderItem item = org.mockito.Mockito.mock(OrderItem.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(2);
        return item;
    }
}
