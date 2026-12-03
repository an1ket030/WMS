package com.aniket.wms.domain.entity;

import com.aniket.wms.domain.enums.OrderStatus;
import com.aniket.wms.domain.exception.InvalidOrderStateException;
import com.aniket.wms.domain.exception.ValidationException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(
        name = "orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_orders_order_number", columnNames = "order_number")
)
public class Order extends BaseEntity {

    @Column(name = "order_number", nullable = false, length = 50)
    private String orderNumber;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 180)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 25)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public Order(String orderNumber, String customerName, String customerEmail, Warehouse warehouse, User createdBy) {
        if (orderNumber == null || orderNumber.isBlank()) {
            throw new ValidationException("Order number must not be blank");
        }
        if (customerName == null || customerName.isBlank()) {
            throw new ValidationException("Customer name must not be blank");
        }
        if (customerEmail == null || customerEmail.isBlank()) {
            throw new ValidationException("Customer email must not be blank");
        }
        this.orderNumber = orderNumber.trim();
        this.customerName = customerName.trim();
        this.customerEmail = customerEmail.trim().toLowerCase();
        this.warehouse = Objects.requireNonNull(warehouse, "Warehouse must not be null");
        this.createdBy = Objects.requireNonNull(createdBy, "Created-by user must not be null");
        this.status = OrderStatus.CREATED;
    }

    public void addItem(Product product, int quantity) {
        if (this.status != OrderStatus.CREATED) {
            throw new InvalidOrderStateException("Items can only be added when order is in CREATED status");
        }
        Objects.requireNonNull(product, "Product must not be null");
        boolean duplicateProduct = items.stream().anyMatch(existing -> {
            Product existingProduct = existing.getProduct();
            if (existingProduct.getId() != null && product.getId() != null) {
                return existingProduct.getId().equals(product.getId());
            }
            return existingProduct.getSku().equalsIgnoreCase(product.getSku());
        });
        if (duplicateProduct) {
            throw new ValidationException("Duplicate product in order: " + product.getSku());
        }
        OrderItem item = new OrderItem(this, product, quantity, product.getUnitPrice());
        this.items.add(item);
    }

    public void confirm() {
        this.status.validateTransitionTo(OrderStatus.CONFIRMED);
        if (items.isEmpty()) {
            throw new ValidationException("An order must contain at least one item before confirmation");
        }
        this.status = OrderStatus.CONFIRMED;
    }

    public void startPicking() {
        this.status.validateTransitionTo(OrderStatus.PICKING);
        this.status = OrderStatus.PICKING;
    }

    public void ship() {
        this.status.validateTransitionTo(OrderStatus.SHIPPED);
        this.status = OrderStatus.SHIPPED;
    }

    public void deliver() {
        this.status.validateTransitionTo(OrderStatus.DELIVERED);
        this.status = OrderStatus.DELIVERED;
    }

    public void cancel() {
        this.status.validateTransitionTo(OrderStatus.CANCELLED);
        this.status = OrderStatus.CANCELLED;
    }

    public BigDecimal getTotalAmount() {
        return items.stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
