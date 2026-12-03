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
import com.aniket.wms.domain.exception.DuplicateResourceException;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.domain.exception.ValidationException;
import com.aniket.wms.dto.request.CreateOrderRequest;
import com.aniket.wms.dto.response.OrderResponse;
import com.aniket.wms.dto.response.PagedResponse;
import com.aniket.wms.mapper.OrderMapper;
import com.aniket.wms.repository.InventoryItemRepository;
import com.aniket.wms.repository.OrderRepository;
import com.aniket.wms.repository.ProductRepository;
import com.aniket.wms.repository.StockMovementRepository;
import com.aniket.wms.repository.UserRepository;
import com.aniket.wms.repository.WarehouseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;
    private final WarehouseRepository warehouses;
    private final UserRepository users;
    private final InventoryItemRepository inventoryItems;
    private final StockMovementRepository movements;
    private final OrderMapper orderMapper;

    public OrderService(
            OrderRepository orders,
            ProductRepository products,
            WarehouseRepository warehouses,
            UserRepository users,
            InventoryItemRepository inventoryItems,
            StockMovementRepository movements,
            OrderMapper orderMapper
    ) {
        this.orders = orders;
        this.products = products;
        this.warehouses = warehouses;
        this.users = users;
        this.inventoryItems = inventoryItems;
        this.movements = movements;
        this.orderMapper = orderMapper;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request, Long createdByUserId) {
        String orderNumber = request.orderNumber().trim();
        if (orders.existsByOrderNumber(orderNumber)) {
            throw new DuplicateResourceException("Order number already exists: " + orderNumber);
        }
        Warehouse warehouse = loadActiveWarehouse(request.warehouseId());
        User creator = loadActiveUser(createdByUserId);
        Order order = new Order(orderNumber, request.customerName(), request.customerEmail(), warehouse, creator);
        request.items().forEach(line -> order.addItem(loadActiveProduct(line.productId()), line.quantity()));
        return orderMapper.toResponse(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        Order order = orders.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found for id: " + id));
        return orderMapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> search(
            OrderStatus status,
            String customer,
            Instant from,
            Instant to,
            Pageable pageable
    ) {
        validateDateRange(from, to);
        Specification<Order> spec = Specification.where(null);
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (customer != null && !customer.isBlank()) {
            String pattern = "%" + customer.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("customerName")), pattern),
                    cb.like(cb.lower(root.get("customerEmail")), pattern)
            ));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<Instant>get("createdAt"), to));
        }
        Page<OrderResponse> page = orders.findAll(spec, pageable).map(orderMapper::toResponse);
        return PagedResponse.from(page);
    }

    @Transactional
    public OrderResponse confirm(Long id, Long performedByUserId) {
        Order order = loadForUpdate(id);
        User actor = loadActiveUser(performedByUserId);
        order.getStatus().validateTransitionTo(OrderStatus.CONFIRMED);
        if (order.getItems().isEmpty()) {
            throw new ValidationException("An order must contain at least one item before confirmation");
        }

        List<StockChange> changes = lockInventory(order);
        changes.forEach(change -> change.inventory().reserve(change.orderItem().getQuantity()));
        inventoryItems.saveAll(changes.stream().map(StockChange::inventory).toList());
        order.confirm();
        saveOrderMovements(order, changes, MovementType.RESERVATION, "Order confirmed", false, actor);
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse startPicking(Long id, Long performedByUserId) {
        Order order = loadForUpdate(id);
        loadActiveUser(performedByUserId);
        order.startPicking();
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse ship(Long id, Long performedByUserId) {
        Order order = loadForUpdate(id);
        User actor = loadActiveUser(performedByUserId);
        order.getStatus().validateTransitionTo(OrderStatus.SHIPPED);
        List<StockChange> changes = lockInventory(order);
        changes.forEach(change -> change.inventory().deduct(change.orderItem().getQuantity()));
        inventoryItems.saveAll(changes.stream().map(StockChange::inventory).toList());
        order.ship();
        saveOrderMovements(order, changes, MovementType.OUTBOUND, "Order shipped", true, actor);
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse deliver(Long id, Long performedByUserId) {
        Order order = loadForUpdate(id);
        loadActiveUser(performedByUserId);
        order.deliver();
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse cancel(Long id, Long performedByUserId) {
        Order order = loadForUpdate(id);
        User actor = loadActiveUser(performedByUserId);
        OrderStatus currentStatus = order.getStatus();
        currentStatus.validateTransitionTo(OrderStatus.CANCELLED);
        if (currentStatus == OrderStatus.CONFIRMED) {
            List<StockChange> changes = lockInventory(order);
            changes.forEach(change -> change.inventory().release(change.orderItem().getQuantity()));
            inventoryItems.saveAll(changes.stream().map(StockChange::inventory).toList());
            saveOrderMovements(order, changes, MovementType.RELEASE, "Confirmed order cancelled", false, actor);
        }
        order.cancel();
        return orderMapper.toResponse(order);
    }

    private Order loadForUpdate(Long id) {
        return orders.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found for id: " + id));
    }

    private List<StockChange> lockInventory(Order order) {
        return order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .map(item -> new StockChange(
                        inventoryItems.findForUpdate(item.getProduct().getId(), order.getWarehouse().getId())
                                .orElseGet(() -> new InventoryItem(item.getProduct(), order.getWarehouse())),
                        item
                ))
                .toList();
    }

    private void saveOrderMovements(
            Order order,
            List<StockChange> changes,
            MovementType type,
            String reason,
            boolean negativeQuantity,
            User actor
    ) {
        for (StockChange change : changes) {
            int quantity = change.orderItem().getQuantity();
            movements.save(new StockMovement(
                    change.orderItem().getProduct(),
                    order.getWarehouse(),
                    type,
                    negativeQuantity ? -quantity : quantity,
                    reason,
                    order.getOrderNumber(),
                    actor
            ));
        }
    }

    private Product loadActiveProduct(Long id) {
        Product product = products.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for id: " + id));
        if (!product.isActive()) {
            throw new ValidationException("Product is inactive: " + product.getSku());
        }
        return product;
    }

    private Warehouse loadActiveWarehouse(Long id) {
        Warehouse warehouse = warehouses.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found for id: " + id));
        if (!warehouse.isActive()) {
            throw new ValidationException("Warehouse is inactive: " + warehouse.getCode());
        }
        return warehouse;
    }

    private User loadActiveUser(Long id) {
        User user = users.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for id: " + id));
        if (!user.isActive()) {
            throw new ValidationException("User is inactive: " + user.getEmail());
        }
        return user;
    }

    private void validateDateRange(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Order start time must be before or equal to end time");
        }
    }

    private record StockChange(InventoryItem inventory, OrderItem orderItem) {
    }
}
