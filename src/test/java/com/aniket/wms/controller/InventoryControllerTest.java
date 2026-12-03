package com.aniket.wms.controller;

import com.aniket.wms.dto.request.ReceiveStockRequest;
import com.aniket.wms.dto.response.InventoryItemResponse;
import com.aniket.wms.security.SecurityConfig;
import com.aniket.wms.service.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
@Import(SecurityConfig.class)
class InventoryControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private InventoryService inventoryService;

    @Test
    void shouldReceiveStockAndReturnUpdatedInventory() throws Exception {
        when(inventoryService.receive(any(ReceiveStockRequest.class))).thenReturn(
                new InventoryItemResponse(10L, 1L, "SKU-1", "Product", "Testing", 2L, "WH-1", "Warehouse",
                        12, 0, 12, 3, null)
        );

        mockMvc.perform(post("/api/v1/inventory/receive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReceiveStockRequest(1L, 2L, 5, "Restock", "PO-1", 3L)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityOnHand").value(12))
                .andExpect(jsonPath("$.availableQuantity").value(12));
    }

    @Test
    void shouldRejectReceiveWhenActorIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/inventory/receive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"warehouseId\":2,\"quantity\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(org.hamcrest.Matchers.hasItem("performedByUserId")));
    }
}
