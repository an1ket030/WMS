package com.aniket.wms.service;

import com.aniket.wms.domain.entity.InventoryItem;
import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.entity.StockMovement;
import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.entity.Warehouse;
import com.aniket.wms.domain.enums.MovementType;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.domain.exception.ValidationException;
import com.aniket.wms.dto.request.AdjustStockRequest;
import com.aniket.wms.dto.request.ReceiveStockRequest;
import com.aniket.wms.dto.request.TransferStockRequest;
import com.aniket.wms.dto.response.InventoryItemResponse;
import com.aniket.wms.dto.response.PagedResponse;
import com.aniket.wms.dto.response.StockMovementResponse;
import com.aniket.wms.dto.response.TransferResponse;
import com.aniket.wms.mapper.InventoryMapper;
import com.aniket.wms.mapper.StockMovementMapper;
import com.aniket.wms.repository.InventoryItemRepository;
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
public class InventoryService {

    private final InventoryItemRepository inventoryItems;
    private final ProductRepository products;
    private final WarehouseRepository warehouses;
    private final UserRepository users;
    private final StockMovementRepository movements;
    private final InventoryMapper inventoryMapper;
    private final StockMovementMapper movementMapper;

    public InventoryService(
            InventoryItemRepository inventoryItems,
            ProductRepository products,
            WarehouseRepository warehouses,
            UserRepository users,
            StockMovementRepository movements,
            InventoryMapper inventoryMapper,
            StockMovementMapper movementMapper
    ) {
        this.inventoryItems = inventoryItems;
        this.products = products;
        this.warehouses = warehouses;
        this.users = users;
        this.movements = movements;
        this.inventoryMapper = inventoryMapper;
        this.movementMapper = movementMapper;
    }

    @Transactional
    public InventoryItemResponse receive(ReceiveStockRequest request, Long performedByUserId) {
        Product product = loadActiveProduct(request.productId());
        Warehouse warehouse = loadActiveWarehouse(request.warehouseId());
        User performedBy = loadActiveUser(performedByUserId);
        InventoryItem item = getOrCreateInventoryItem(product, warehouse);
        item.receive(request.quantity());
        InventoryItem saved = inventoryItems.save(item);
        movements.save(new StockMovement(
                product, warehouse, MovementType.INBOUND, request.quantity(), normalize(request.reason()),
                normalize(request.referenceId()), performedBy
        ));
        return inventoryMapper.toResponse(saved);
    }

    @Transactional
    public InventoryItemResponse adjust(AdjustStockRequest request, Long performedByUserId) {
        if (request.quantityDelta() == 0) {
            throw new ValidationException("Adjustment quantity must not be zero");
        }
        Product product = loadActiveProduct(request.productId());
        Warehouse warehouse = loadActiveWarehouse(request.warehouseId());
        User performedBy = loadActiveUser(performedByUserId);
        InventoryItem item = getOrCreateInventoryItem(product, warehouse);
        item.adjust(request.quantityDelta());
        InventoryItem saved = inventoryItems.save(item);
        movements.save(new StockMovement(
                product, warehouse, MovementType.ADJUSTMENT, request.quantityDelta(), request.reason().trim(),
                normalize(request.referenceId()), performedBy
        ));
        return inventoryMapper.toResponse(saved);
    }

    @Transactional
    public TransferResponse transfer(TransferStockRequest request, Long performedByUserId) {
        if (request.sourceWarehouseId().equals(request.targetWarehouseId())) {
            throw new ValidationException("Source and target warehouses must be different");
        }

        Product product = loadActiveProduct(request.productId());
        Warehouse sourceWarehouse = loadActiveWarehouse(request.sourceWarehouseId());
        Warehouse targetWarehouse = loadActiveWarehouse(request.targetWarehouseId());
        User performedBy = loadActiveUser(performedByUserId);

        List<Warehouse> lockOrder = List.of(sourceWarehouse, targetWarehouse).stream()
                .sorted(Comparator.comparing(Warehouse::getId))
                .toList();
        InventoryItem first = getOrCreateInventoryItem(product, lockOrder.get(0));
        InventoryItem second = getOrCreateInventoryItem(product, lockOrder.get(1));
        InventoryItem source = sourceWarehouse.getId().equals(first.getWarehouse().getId()) ? first : second;
        InventoryItem target = source == first ? second : first;

        source.outbound(request.quantity());
        target.receive(request.quantity());
        inventoryItems.save(source);
        inventoryItems.save(target);

        String reason = request.reason().trim();
        String referenceId = normalize(request.referenceId());
        movements.save(new StockMovement(
                product, sourceWarehouse, MovementType.TRANSFER_OUT, -request.quantity(), reason, referenceId, performedBy
        ));
        movements.save(new StockMovement(
                product, targetWarehouse, MovementType.TRANSFER_IN, request.quantity(), reason, referenceId, performedBy
        ));
        return new TransferResponse(inventoryMapper.toResponse(source), inventoryMapper.toResponse(target));
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryItemResponse> search(
            String query,
            Long warehouseId,
            String category,
            Pageable pageable
    ) {
        if (warehouseId != null) {
            loadActiveWarehouse(warehouseId);
        }
        String queryPattern = query == null || query.isBlank() ? "" : "%" + query.trim().toLowerCase() + "%";
        String categoryFilter = category == null ? "" : category.trim();
        Page<InventoryItemResponse> page = inventoryItems
                .searchInventory(queryPattern, warehouseId, categoryFilter, pageable)
                .map(inventoryMapper::toResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> findLowStock(Long warehouseId) {
        if (warehouseId != null) {
            loadActiveWarehouse(warehouseId);
        }
        return inventoryItems.findLowStockItems(warehouseId)
                .stream()
                .map(inventoryMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<StockMovementResponse> getMovements(
            Long productId,
            Long warehouseId,
            MovementType type,
            Instant from,
            Instant to,
            Pageable pageable
    ) {
        if (productId != null && !products.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found for id: " + productId);
        }
        if (warehouseId != null && !warehouses.existsById(warehouseId)) {
            throw new ResourceNotFoundException("Warehouse not found for id: " + warehouseId);
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Movement start time must be before or equal to end time");
        }

        Specification<StockMovement> spec = Specification.where(null);
        if (productId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("product").get("id"), productId));
        }
        if (warehouseId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("warehouse").get("id"), warehouseId));
        }
        if (type != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("type"), type));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<Instant>get("createdAt"), to));
        }

        Page<StockMovementResponse> page = movements.findAll(spec, pageable).map(movementMapper::toResponse);
        return PagedResponse.from(page);
    }

    private InventoryItem getOrCreateInventoryItem(Product product, Warehouse warehouse) {
        return inventoryItems.findForUpdate(product.getId(), warehouse.getId())
                .orElseGet(() -> new InventoryItem(product, warehouse));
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
