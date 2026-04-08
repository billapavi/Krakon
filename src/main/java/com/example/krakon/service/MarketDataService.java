package com.example.krakon.service;

import com.example.krakon.exception.ResourceNotFoundException;
import com.example.krakon.model.MarketData;
import com.example.krakon.model.enums.AssetType;
import com.example.krakon.repository.MarketDataRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class MarketDataService {

    private final MarketDataRepository marketDataRepository;
    private final Random random = new Random();

    public MarketData getLatestPrice(String symbol) {
        return marketDataRepository.findTopBySymbolOrderByTimestampDesc(symbol)
                .orElseThrow(() -> new ResourceNotFoundException("MarketData", symbol));
    }

    public List<MarketData> getByAssetType(AssetType assetType) {
        return marketDataRepository.findByAssetType(assetType);
    }

    public List<MarketData> getAll() {
        return marketDataRepository.findAll();
    }

    public MarketData upsertMarketData(String symbol, AssetType assetType, BigDecimal price, BigDecimal volume) {
        MarketData data = marketDataRepository.findTopBySymbolOrderByTimestampDesc(symbol)
                .orElse(new MarketData());

        BigDecimal changePercent = data.getCurrentPrice() != null && data.getCurrentPrice().compareTo(BigDecimal.ZERO) > 0
                ? price.subtract(data.getCurrentPrice())
                        .divide(data.getCurrentPrice(), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                : BigDecimal.ZERO;

        data.setSymbol(symbol.toUpperCase());
        data.setAssetType(assetType);
        data.setCurrentPrice(price);
        data.setOpenPrice(data.getOpenPrice() != null ? data.getOpenPrice() : price);
        data.setHighPrice(data.getHighPrice() != null ? price.max(data.getHighPrice()) : price);
        data.setLowPrice(data.getLowPrice() != null ? price.min(data.getLowPrice()) : price);
        data.setClosePrice(price);
        data.setVolume(volume);
        data.setChangePercent(changePercent);
        data.setTimestamp(Instant.now());

        return marketDataRepository.save(data);
    }
}
