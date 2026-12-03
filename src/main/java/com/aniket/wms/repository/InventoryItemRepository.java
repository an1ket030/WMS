package com.aniket.wms.repository;

import com.aniket.wms.domain.entity.InventoryItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItem i WHERE i.product.id = :productId AND i.warehouse.id = :warehouseId")
    Optional<InventoryItem> findForUpdate(
            @Param("productId") Long productId,
            @Param("warehouseId") Long warehouseId
    );

    @EntityGraph(attributePaths = {"product", "warehouse"})
    Page<InventoryItem> findByWarehouseId(Long warehouseId, Pageable pageable);

    @EntityGraph(attributePaths = {"product", "warehouse"})
    @Query("""
            SELECT i FROM InventoryItem i
            JOIN i.product p
            JOIN i.warehouse w
            WHERE p.active = true AND w.active = true
              AND (:warehouseId IS NULL OR w.id = :warehouseId)
              AND (:categoryPattern = '' OR LOWER(p.category) = LOWER(:categoryPattern))
              AND (:queryPattern = '' OR LOWER(p.sku) LIKE :queryPattern OR LOWER(p.name) LIKE :queryPattern)
            """)
    Page<InventoryItem> searchInventory(
            @Param("queryPattern") String queryPattern,
            @Param("warehouseId") Long warehouseId,
            @Param("categoryPattern") String categoryPattern,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM InventoryItem i
            JOIN FETCH i.product p
            JOIN FETCH i.warehouse w
            WHERE p.active = true
              AND w.active = true
              AND (i.quantityOnHand - i.quantityReserved) <= p.reorderLevel
              AND (:warehouseId IS NULL OR w.id = :warehouseId)
            ORDER BY (i.quantityOnHand - i.quantityReserved) ASC, p.sku ASC
            """)
    List<InventoryItem> findLowStockItems(@Param("warehouseId") Long warehouseId);
}
