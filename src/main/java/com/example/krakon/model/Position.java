package com.example.krakon.model;

import com.example.krakon.model.enums.AssetType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class Position {

    private String symbol;
    private AssetType assetType;
    private BigDecimal quantity;
    private BigDecimal averageBuyPrice;
    private BigDecimal currentPrice;
    private BigDecimal marketValue;
    private BigDecimal unrealizedPnl;
    private BigDecimal unrealizedPnlPercent;
    private Instant lastUpdated;
}
