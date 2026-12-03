package com.aniket.wms.controller;

import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.enums.Role;
import com.aniket.wms.dto.request.ReceiveStockRequest;
import com.aniket.wms.dto.response.InventoryItemResponse;
import com.aniket.wms.security.JsonAccessDeniedHandler;
import com.aniket.wms.security.JsonAuthenticationEntryPoint;
import com.aniket.wms.security.JwtService;
import com.aniket.wms.security.SecurityConfig;
import com.aniket.wms.security.WmsUserDetails;
import com.aniket.wms.security.WmsUserDetailsService;
import com.aniket.wms.service.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@WebMvcTest(InventoryController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class})
class InventoryControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private InventoryService inventoryService;
    @MockBean private JwtService jwtService;
    @MockBean private WmsUserDetailsService userDetailsService;

    @Test
    void shouldReceiveStockAndReturnUpdatedInventory() throws Exception {
        when(inventoryService.receive(any(ReceiveStockRequest.class), org.mockito.ArgumentMatchers.eq(3L))).thenReturn(
                new InventoryItemResponse(10L, 1L, "SKU-1", "Product", "Testing", 2L, "WH-1", "Warehouse",
                        12, 0, 12, 3, null)
        );

        mockMvc.perform(post("/api/v1/inventory/receive")
                        .with(manager())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReceiveStockRequest(1L, 2L, 5, "Restock", "PO-1")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityOnHand").value(12))
                .andExpect(jsonPath("$.availableQuantity").value(12));
        verify(inventoryService).receive(any(ReceiveStockRequest.class), 3L);
    }

    @Test
    void shouldRejectReceiveWhenQuantityIsNotPositive() throws Exception {
        mockMvc.perform(post("/api/v1/inventory/receive")
                        .with(manager())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"warehouseId\":2,\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(org.hamcrest.Matchers.hasItem("quantity")));
    }

    private RequestPostProcessor manager() {
        User manager = org.mockito.Mockito.mock(User.class);
        org.mockito.Mockito.when(manager.getId()).thenReturn(3L);
        org.mockito.Mockito.when(manager.getEmail()).thenReturn("manager@example.com");
        org.mockito.Mockito.when(manager.getRole()).thenReturn(Role.MANAGER);
        org.mockito.Mockito.when(manager.isActive()).thenReturn(true);
        return user(new WmsUserDetails(manager));
    }
}
