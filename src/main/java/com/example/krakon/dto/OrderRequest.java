package com.example.krakon.dto;

import com.example.krakon.model.enums.AssetType;
import com.example.krakon.model.enums.OrderType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OrderRequest(
        @NotBlank(message = "Symbol is required")
        String symbol,

        @NotNull(message = "Asset type is required")
        AssetType assetType,

        @NotNull(message = "Order type is required")
        OrderType orderType,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.000001", message = "Quantity must be greater than zero")
        BigDecimal quantity,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        BigDecimal price
) {}
