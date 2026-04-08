package com.example.krakon.model;

import com.example.krakon.model.enums.AssetType;
import com.example.krakon.model.enums.OrderStatus;
import com.example.krakon.model.enums.OrderType;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Document(collection = "orders")
public class Order {

    @Id
    private String id;
    private String userId;
    private String symbol;
    private AssetType assetType;
    private OrderType orderType;
    private OrderStatus status;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal filledQuantity;
    private Instant createdAt;
    private Instant updatedAt;
}
