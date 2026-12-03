package com.aniket.wms.service;

import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.exception.DuplicateResourceException;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.dto.request.CreateProductRequest;
import com.aniket.wms.dto.request.UpdateProductRequest;
import com.aniket.wms.dto.response.PagedResponse;
import com.aniket.wms.dto.response.ProductResponse;
import com.aniket.wms.mapper.ProductMapper;
import com.aniket.wms.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public ProductService(ProductRepository productRepository, ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        String normalizedSku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new DuplicateResourceException("Product SKU already exists: " + normalizedSku);
        }

        Product created = productRepository.save(productMapper.toEntity(request));
        return productMapper.toResponse(created);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return productMapper.toResponse(loadProduct(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> getProducts(
            String name,
            String category,
            Boolean active,
            Pageable pageable
    ) {
        Page<ProductResponse> results = productRepository
                .findAll(buildFilterSpec(name, category, active), pageable)
                .map(productMapper::toResponse);
        return PagedResponse.from(results);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        Product existing = loadProduct(id);
        existing.updateDetails(
                request.name(),
                request.description(),
                request.category(),
                request.unitPrice(),
                request.reorderLevel()
        );
        return productMapper.toResponse(productRepository.save(existing));
    }

    @Transactional
    public void softDeleteProduct(Long id) {
        Product existing = loadProduct(id);
        existing.deactivate();
        productRepository.save(existing);
    }

    private Product loadProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No product found with id: " + id));
    }

    private Specification<Product> buildFilterSpec(String name, String category, Boolean active) {
        Specification<Product> spec = Specification.where(null);
        if (name != null && !name.isBlank()) {
            String searchPattern = "%" + name.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("name")), searchPattern));
        }
        if (category != null && !category.isBlank()) {
            String targetCategory = category.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("category")), targetCategory));
        }
        if (active != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("active"), active));
        }
        return spec;
    }
}
