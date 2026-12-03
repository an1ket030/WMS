package com.aniket.wms.controller;

import com.aniket.wms.domain.enums.OrderStatus;
import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.enums.Role;
import com.aniket.wms.dto.response.OrderResponse;
import com.aniket.wms.security.JsonAccessDeniedHandler;
import com.aniket.wms.security.JsonAuthenticationEntryPoint;
import com.aniket.wms.security.JwtService;
import com.aniket.wms.security.SecurityConfig;
import com.aniket.wms.security.WmsUserDetails;
import com.aniket.wms.security.WmsUserDetailsService;
import com.aniket.wms.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class})
class OrderControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private OrderService orderService;
    @MockBean private JwtService jwtService;
    @MockBean private WmsUserDetailsService userDetailsService;

    @Test
    void shouldRejectInvalidOrderRequest() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .with(staff())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNumber\":\"ORD-1\",\"customerName\":\"Customer\",\"customerEmail\":\"bad-email\",\"warehouseId\":1,\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void shouldExposeOrderConfirmationEndpoint() throws Exception {
        when(orderService.confirm(10L, 1L)).thenReturn(new OrderResponse(
                10L, "ORD-10", "Customer", "customer@example.com", OrderStatus.CONFIRMED,
                1L, "WH-1", "Warehouse", 1L, "Admin", List.of(), BigDecimal.ZERO, null, null
        ));

        mockMvc.perform(post("/api/v1/orders/10/confirm").with(manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        verify(orderService).confirm(10L, 1L);
    }

    private RequestPostProcessor staff() {
        User staff = org.mockito.Mockito.mock(User.class);
        org.mockito.Mockito.when(staff.getId()).thenReturn(2L);
        org.mockito.Mockito.when(staff.getEmail()).thenReturn("staff@example.com");
        org.mockito.Mockito.when(staff.getRole()).thenReturn(Role.STAFF);
        org.mockito.Mockito.when(staff.isActive()).thenReturn(true);
        return user(new WmsUserDetails(staff));
    }

    private RequestPostProcessor manager() {
        User manager = org.mockito.Mockito.mock(User.class);
        org.mockito.Mockito.when(manager.getId()).thenReturn(1L);
        org.mockito.Mockito.when(manager.getEmail()).thenReturn("manager@example.com");
        org.mockito.Mockito.when(manager.getRole()).thenReturn(Role.MANAGER);
        org.mockito.Mockito.when(manager.isActive()).thenReturn(true);
        return user(new WmsUserDetails(manager));
    }
}
