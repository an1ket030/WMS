package com.aniket.wms.controller;

import com.aniket.wms.dto.request.CreateProductRequest;
import com.aniket.wms.dto.response.ProductResponse;
import com.aniket.wms.security.JsonAccessDeniedHandler;
import com.aniket.wms.security.JsonAuthenticationEntryPoint;
import com.aniket.wms.security.JwtService;
import com.aniket.wms.security.SecurityConfig;
import com.aniket.wms.security.WmsUserDetailsService;
import com.aniket.wms.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class})
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private WmsUserDetailsService userDetailsService;

    @Test
    @WithMockUser(roles = "MANAGER")
    void shouldCreateProductAndReturnCreated() throws Exception {
        when(productService.createProduct(any(CreateProductRequest.class))).thenReturn(
                new ProductResponse(1L, "SKU-TEST-001", "Test Product", null, "Testing",
                        new BigDecimal("12.50"), 3, true, Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-01-01T00:00:00Z"))
        );

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProductRequest(
                                "SKU-TEST-001", "Test Product", null, "Testing", new BigDecimal("12.50"), 3
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sku").value("SKU-TEST-001"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void shouldReturnStructuredValidationErrorForInvalidProduct() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"\",\"name\":\"\",\"category\":\"\",\"unitPrice\":0,\"reorderLevel\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/v1/products"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void shouldRejectUnsupportedSortField() throws Exception {
        mockMvc.perform(get("/api/v1/products").param("sortBy", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request payload or parameter format"));
    }
}
