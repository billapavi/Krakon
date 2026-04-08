package com.example.krakon.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Document(collection = "portfolios")
public class Portfolio {

    @Id
    private String id;
    private String userId;
    private BigDecimal cashBalance;
    private BigDecimal totalValue;
    private BigDecimal totalInvested;
    private BigDecimal realizedPnl;
    private List<Position> positions;
    private Instant createdAt;
    private Instant updatedAt;
}
