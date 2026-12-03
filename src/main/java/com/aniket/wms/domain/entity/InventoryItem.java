package com.aniket.wms.domain.entity;

import com.aniket.wms.domain.exception.InsufficientStockException;
import com.aniket.wms.domain.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.util.Objects;

@Entity
@Table(
        name = "inventory_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_inventory_product_warehouse",
                columnNames = {"product_id", "warehouse_id"}
        )
)
public class InventoryItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand = 0;

    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved = 0;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    protected InventoryItem() {
    }

    public InventoryItem(Product product, Warehouse warehouse) {
        this.product = Objects.requireNonNull(product, "Product must not be null");
        this.warehouse = Objects.requireNonNull(warehouse, "Warehouse must not be null");
        this.quantityOnHand = 0;
        this.quantityReserved = 0;
    }

    public int getAvailableQuantity() {
        return quantityOnHand - quantityReserved;
    }

    public void receive(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("Inbound quantity must be positive");
        }
        try {
            this.quantityOnHand = Math.addExact(this.quantityOnHand, quantity);
        } catch (ArithmeticException ex) {
            throw new ValidationException("Inbound quantity exceeds the maximum supported stock level");
        }
    }

    public void outbound(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("Outbound quantity must be positive");
        }
        int available = getAvailableQuantity();
        if (available < quantity) {
            throw new InsufficientStockException(
                    "Insufficient available stock for SKU " + product.getSku()
                            + " in warehouse " + warehouse.getCode()
                            + ": available=" + available + ", requested=" + quantity
            );
        }
        this.quantityOnHand -= quantity;
    }

    public void adjust(int delta) {
        if (delta == 0) {
            throw new ValidationException("Adjustment delta must not be zero");
        }
        int updatedOnHand;
        try {
            updatedOnHand = Math.addExact(this.quantityOnHand, delta);
        } catch (ArithmeticException ex) {
            throw new ValidationException("Adjustment exceeds the maximum supported stock level");
        }
        if (updatedOnHand < this.quantityReserved) {
            throw new InsufficientStockException(
                    "Adjustment would reduce on-hand stock (" + updatedOnHand
                            + ") below reserved quantity (" + this.quantityReserved + ")"
            );
        }
        this.quantityOnHand = updatedOnHand;
    }

    public void reserve(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("Reservation quantity must be positive");
        }
        int available = getAvailableQuantity();
        if (available < quantity) {
            throw new InsufficientStockException(
                    "Insufficient available stock to reserve for SKU " + product.getSku()
                            + " in warehouse " + warehouse.getCode()
                            + ": available=" + available + ", requested=" + quantity
            );
        }
        this.quantityReserved += quantity;
    }

    public void release(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("Release quantity must be positive");
        }
        if (this.quantityReserved < quantity) {
            throw new ValidationException(
                    "Cannot release " + quantity + " units; only " + this.quantityReserved + " reserved"
            );
        }
        this.quantityReserved -= quantity;
    }

    public void deduct(int quantity) {
        if (quantity <= 0) {
            throw new ValidationException("Deduction quantity must be positive");
        }
        if (this.quantityReserved < quantity) {
            throw new InsufficientStockException(
                    "Cannot deduct " + quantity + " units; only " + this.quantityReserved + " reserved"
            );
        }
        if (this.quantityOnHand < quantity) {
            throw new InsufficientStockException(
                    "Cannot deduct " + quantity + " units; only " + this.quantityOnHand + " on hand"
            );
        }
        this.quantityReserved -= quantity;
        this.quantityOnHand -= quantity;
    }

    public Product getProduct() {
        return product;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public int getQuantityReserved() {
        return quantityReserved;
    }

    public Long getVersion() {
        return version;
    }
}
