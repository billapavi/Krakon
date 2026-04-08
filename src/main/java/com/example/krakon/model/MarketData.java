package com.example.krakon.model;

import com.example.krakon.model.enums.AssetType;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Document(collection = "market_data")
public class MarketData {

    @Id
    private String id;
    private String symbol;
    private AssetType assetType;
    private BigDecimal openPrice;
    private BigDecimal highPrice;
    private BigDecimal lowPrice;
    private BigDecimal closePrice;
    private BigDecimal currentPrice;
    private BigDecimal volume;
    private BigDecimal changePercent;
    private Instant timestamp;
}
