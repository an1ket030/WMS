package com.aniket.wms.domain.entity;

import com.aniket.wms.domain.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "warehouses",
        uniqueConstraints = @UniqueConstraint(name = "uk_warehouses_code", columnNames = "code")
)
public class Warehouse extends BaseEntity {

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 255)
    private String location;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private boolean active = true;

    protected Warehouse() {
    }

    public Warehouse(String code, String name, String location, Integer capacity) {
        validateFields(code, name, location, capacity);
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.location = location.trim();
        this.capacity = capacity;
        this.active = true;
    }

    public void updateDetails(String name, String location, Integer capacity, boolean active) {
        validateFields(this.code, name, location, capacity);
        this.name = name.trim();
        this.location = location.trim();
        this.capacity = capacity;
        this.active = active;
    }

    private void validateFields(String code, String name, String location, Integer capacity) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Warehouse code must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Warehouse name must not be blank");
        }
        if (location == null || location.isBlank()) {
            throw new ValidationException("Warehouse location must not be blank");
        }
        if (capacity == null || capacity <= 0) {
            throw new ValidationException("Warehouse capacity must be positive");
        }
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public boolean isActive() {
        return active;
    }
}
