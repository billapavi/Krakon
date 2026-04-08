package com.example.krakon.dto;

import com.example.krakon.model.Trade;
import com.example.krakon.model.enums.AssetType;
import com.example.krakon.model.enums.OrderType;

import java.math.BigDecimal;
import java.time.Instant;

public record TradeResponse(
        String id,
        String orderId,
        String userId,
        String symbol,
        AssetType assetType,
        OrderType tradeType,
        BigDecimal quantity,
        BigDecimal price,
        BigDecimal totalValue,
        BigDecimal fee,
        Instant executedAt
) {
    public static TradeResponse from(Trade trade) {
        return new TradeResponse(
                trade.getId(),
                trade.getOrderId(),
                trade.getUserId(),
                trade.getSymbol(),
                trade.getAssetType(),
                trade.getTradeType(),
                trade.getQuantity(),
                trade.getPrice(),
                trade.getTotalValue(),
                trade.getFee(),
                trade.getExecutedAt()
        );
    }
}
