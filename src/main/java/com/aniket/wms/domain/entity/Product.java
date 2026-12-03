package com.aniket.wms.domain.entity;

import com.aniket.wms.domain.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(
        name = "products",
        uniqueConstraints = @UniqueConstraint(name = "uk_products_sku", columnNames = "sku")
)
public class Product extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "reorder_level", nullable = false)
    private Integer reorderLevel;

    @Column(nullable = false)
    private boolean active = true;

    protected Product() {
    }

    public Product(String sku, String name, String description, String category, BigDecimal unitPrice, Integer reorderLevel) {
        validateFields(sku, name, category, unitPrice, reorderLevel);
        this.sku = sku.trim().toUpperCase();
        this.name = name.trim();
        this.description = description != null ? description.trim() : null;
        this.category = category.trim();
        this.unitPrice = unitPrice;
        this.reorderLevel = reorderLevel;
        this.active = true;
    }

    public void updateDetails(String name, String description, String category, BigDecimal unitPrice, Integer reorderLevel) {
        validateFields(this.sku, name, category, unitPrice, reorderLevel);
        this.name = name.trim();
        this.description = description != null ? description.trim() : null;
        this.category = category.trim();
        this.unitPrice = unitPrice;
        this.reorderLevel = reorderLevel;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    private void validateFields(String sku, String name, String category, BigDecimal unitPrice, Integer reorderLevel) {
        if (sku == null || sku.isBlank()) {
            throw new ValidationException("Product SKU must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Product name must not be blank");
        }
        if (category == null || category.isBlank()) {
            throw new ValidationException("Product category must not be blank");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Product unit price must be positive");
        }
        if (reorderLevel == null || reorderLevel < 0) {
            throw new ValidationException("Product reorder level must be zero or greater");
        }
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public Integer getReorderLevel() {
        return reorderLevel;
    }

    public boolean isActive() {
        return active;
    }
}
