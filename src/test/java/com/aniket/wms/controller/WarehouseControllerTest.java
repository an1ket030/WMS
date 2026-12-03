package com.aniket.wms.controller;

import com.aniket.wms.dto.request.CreateWarehouseRequest;
import com.aniket.wms.dto.response.WarehouseResponse;
import com.aniket.wms.security.JsonAccessDeniedHandler;
import com.aniket.wms.security.JsonAuthenticationEntryPoint;
import com.aniket.wms.security.JwtService;
import com.aniket.wms.security.SecurityConfig;
import com.aniket.wms.security.WmsUserDetailsService;
import com.aniket.wms.service.WarehouseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WarehouseController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class})
class WarehouseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WarehouseService warehouseService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private WmsUserDetailsService userDetailsService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldCreateWarehouseAndReturnCreated() throws Exception {
        when(warehouseService.createWarehouse(any(CreateWarehouseRequest.class))).thenReturn(
                new WarehouseResponse(1L, "WH-TEST", "Test Warehouse", "Test City", 1000, true,
                        Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-01-01T00:00:00Z"))
        );

        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateWarehouseRequest("WH-TEST", "Test Warehouse", "Test City", 1000)
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("WH-TEST"))
                .andExpect(jsonPath("$.capacity").value(1000));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnStructuredValidationErrorForInvalidWarehouse() throws Exception {
        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"name\":\"\",\"location\":\"\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void shouldRejectInvalidPagination() throws Exception {
        mockMvc.perform(get("/api/v1/warehouses/1/inventory").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
