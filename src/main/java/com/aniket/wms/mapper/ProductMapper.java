package com.aniket.wms.mapper;

import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.dto.request.CreateProductRequest;
import com.aniket.wms.dto.response.ProductResponse;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toEntity(CreateProductRequest request) {
        return new Product(
                request.sku(),
                request.name(),
                request.description(),
                request.category(),
                request.unitPrice(),
                request.reorderLevel()
        );
    }

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory(),
                product.getUnitPrice(),
                product.getReorderLevel(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
