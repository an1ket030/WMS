package com.aniket.wms.service;

import com.aniket.wms.domain.entity.Product;
import com.aniket.wms.domain.exception.DuplicateResourceException;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.dto.request.CreateProductRequest;
import com.aniket.wms.mapper.ProductMapper;
import com.aniket.wms.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductService productService;

    @Test
    void shouldRejectDuplicateSkuWithoutSaving() {
        when(productRepository.existsBySkuIgnoreCase("SKU-1")).thenReturn(true);
        CreateProductRequest request = new CreateProductRequest(
                " sku-1 ", "Product", null, "Category", new BigDecimal("10.00"), 2
        );

        assertThrows(DuplicateResourceException.class, () -> productService.createProduct(request));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldSoftDeleteProductByDeactivatingIt() {
        Product product = new Product("SKU-1", "Product", null, "Category", new BigDecimal("10.00"), 2);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.softDeleteProduct(1L);

        assertFalse(product.isActive());
        verify(productRepository).save(product);
    }

    @Test
    void shouldReportMissingProduct() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.getProductById(99L));
    }
}
