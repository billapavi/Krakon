package com.example.krakon.model;

import com.example.krakon.model.enums.AssetType;
import com.example.krakon.model.enums.OrderType;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Document(collection = "trades")
public class Trade {

    @Id
    private String id;
    private String orderId;
    private String userId;
    private String symbol;
    private AssetType assetType;
    private OrderType tradeType;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal totalValue;
    private BigDecimal fee;
    private Instant executedAt;
}
