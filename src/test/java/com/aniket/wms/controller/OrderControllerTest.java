package com.aniket.wms.controller;

import com.aniket.wms.domain.enums.OrderStatus;
import com.aniket.wms.dto.response.OrderResponse;
import com.aniket.wms.security.SecurityConfig;
import com.aniket.wms.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private OrderService orderService;

    @Test
    void shouldRejectInvalidOrderRequest() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNumber\":\"ORD-1\",\"customerName\":\"Customer\",\"customerEmail\":\"bad-email\",\"warehouseId\":1,\"createdByUserId\":1,\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void shouldExposeOrderConfirmationEndpoint() throws Exception {
        when(orderService.confirm(10L)).thenReturn(new OrderResponse(
                10L, "ORD-10", "Customer", "customer@example.com", OrderStatus.CONFIRMED,
                1L, "WH-1", "Warehouse", 1L, "Admin", List.of(), BigDecimal.ZERO, null, null
        ));

        mockMvc.perform(post("/api/v1/orders/10/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        verify(orderService).confirm(10L);
    }
}
