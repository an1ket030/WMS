package com.aniket.wms.domain.entity;

import com.aniket.wms.domain.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(
        name = "order_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_order_items_order_product",
                columnNames = {"order_id", "product_id"}
        )
)
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price_at_order_time", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceAtOrderTime;

    protected OrderItem() {
    }

    OrderItem(Order order, Product product, int quantity, BigDecimal unitPriceAtOrderTime) {
        if (quantity <= 0) {
            throw new ValidationException("Order item quantity must be positive");
        }
        if (unitPriceAtOrderTime == null || unitPriceAtOrderTime.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Unit price at order time must be positive");
        }
        this.order = Objects.requireNonNull(order, "Order must not be null");
        this.product = Objects.requireNonNull(product, "Product must not be null");
        this.quantity = quantity;
        this.unitPriceAtOrderTime = unitPriceAtOrderTime;
    }

    public BigDecimal getLineTotal() {
        return unitPriceAtOrderTime.multiply(BigDecimal.valueOf(quantity));
    }

    public Order getOrder() {
        return order;
    }

    public Product getProduct() {
        return product;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPriceAtOrderTime() {
        return unitPriceAtOrderTime;
    }
}
