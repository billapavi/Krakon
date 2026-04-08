package com.example.krakon.dto;

import com.example.krakon.model.Order;
import com.example.krakon.model.enums.AssetType;
import com.example.krakon.model.enums.OrderStatus;
import com.example.krakon.model.enums.OrderType;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        String id,
        String userId,
        String symbol,
        AssetType assetType,
        OrderType orderType,
        OrderStatus status,
        BigDecimal quantity,
        BigDecimal price,
        BigDecimal filledQuantity,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getSymbol(),
                order.getAssetType(),
                order.getOrderType(),
                order.getStatus(),
                order.getQuantity(),
                order.getPrice(),
                order.getFilledQuantity(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
