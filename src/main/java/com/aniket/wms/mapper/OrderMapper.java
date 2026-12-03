package com.aniket.wms.mapper;

import com.aniket.wms.domain.entity.Order;
import com.aniket.wms.domain.entity.OrderItem;
import com.aniket.wms.dto.response.OrderItemResponse;
import com.aniket.wms.dto.response.OrderResponse;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getStatus(),
                order.getWarehouse().getId(),
                order.getWarehouse().getCode(),
                order.getWarehouse().getName(),
                order.getCreatedBy().getId(),
                order.getCreatedBy().getName(),
                order.getItems().stream().map(this::toItemResponse).toList(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnitPriceAtOrderTime(),
                item.getLineTotal()
        );
    }
}
