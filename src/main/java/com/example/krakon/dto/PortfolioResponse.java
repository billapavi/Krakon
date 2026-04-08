package com.example.krakon.dto;

import com.example.krakon.model.Portfolio;
import com.example.krakon.model.Position;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PortfolioResponse(
        String id,
        String userId,
        BigDecimal cashBalance,
        BigDecimal totalValue,
        BigDecimal totalInvested,
        BigDecimal realizedPnl,
        List<Position> positions,
        Instant updatedAt
) {
    public static PortfolioResponse from(Portfolio portfolio) {
        return new PortfolioResponse(
                portfolio.getId(),
                portfolio.getUserId(),
                portfolio.getCashBalance(),
                portfolio.getTotalValue(),
                portfolio.getTotalInvested(),
                portfolio.getRealizedPnl(),
                portfolio.getPositions(),
                portfolio.getUpdatedAt()
        );
    }
}
