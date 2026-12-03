package com.aniket.wms.controller;

import com.aniket.wms.domain.enums.OrderStatus;
import com.aniket.wms.dto.request.CreateOrderRequest;
import com.aniket.wms.dto.response.OrderResponse;
import com.aniket.wms.dto.response.PagedResponse;
import com.aniket.wms.security.WmsUserDetails;
import com.aniket.wms.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@SecurityRequirement(name = "bearerAuth")
@Validated
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @Operation(summary = "Create an order")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal WmsUserDetails principal
    ) {
        return orderService.create(request, principal.getUser().getId());
    }

    @GetMapping("/{id}")
    public OrderResponse getById(@PathVariable Long id) {
        return orderService.getById(id);
    }

    @GetMapping
    @Operation(summary = "Search orders by status, customer, or date")
    public PagedResponse<OrderResponse> search(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        Pageable pageable = createPageable(page, size, sortBy, direction);
        return orderService.search(status, customer, from, to, pageable);
    }

    @PostMapping("/{id}/confirm")
    public OrderResponse confirm(@PathVariable Long id, @AuthenticationPrincipal WmsUserDetails principal) {
        return orderService.confirm(id, principal.getUser().getId());
    }

    @PostMapping("/{id}/pick")
    public OrderResponse pick(@PathVariable Long id, @AuthenticationPrincipal WmsUserDetails principal) {
        return orderService.startPicking(id, principal.getUser().getId());
    }

    @PostMapping("/{id}/ship")
    public OrderResponse ship(@PathVariable Long id, @AuthenticationPrincipal WmsUserDetails principal) {
        return orderService.ship(id, principal.getUser().getId());
    }

    @PostMapping("/{id}/deliver")
    public OrderResponse deliver(@PathVariable Long id, @AuthenticationPrincipal WmsUserDetails principal) {
        return orderService.deliver(id, principal.getUser().getId());
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, @AuthenticationPrincipal WmsUserDetails principal) {
        return orderService.cancel(id, principal.getUser().getId());
    }

    private Pageable createPageable(int page, int size, String sortBy, String direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        if (!List.of("id", "createdAt", "updatedAt", "orderNumber", "customerName", "status").contains(sortBy)) {
            throw new IllegalArgumentException("Unsupported order sort field: " + sortBy);
        }
        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        return PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
    }
}
