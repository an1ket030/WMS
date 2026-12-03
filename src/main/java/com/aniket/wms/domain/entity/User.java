package com.aniket.wms.domain.entity;

import com.aniket.wms.domain.enums.Role;
import com.aniket.wms.domain.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;

@Entity
@Table(
        name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email")
)
public class User extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    protected User() {
    }

    public User(String name, String email, String passwordHash, Role role) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("User name must not be blank");
        }
        if (email == null || email.isBlank()) {
            throw new ValidationException("User email must not be blank");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new ValidationException("Password hash must not be blank");
        }
        this.name = name.trim();
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.role = Objects.requireNonNull(role, "User role must not be null");
        this.active = true;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole, "Role must not be null");
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }
}
