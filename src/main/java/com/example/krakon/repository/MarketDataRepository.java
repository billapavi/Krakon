package com.example.krakon.repository;

import com.example.krakon.model.MarketData;
import com.example.krakon.model.enums.AssetType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MarketDataRepository extends MongoRepository<MarketData, String> {

    Optional<MarketData> findTopBySymbolOrderByTimestampDesc(String symbol);

    List<MarketData> findByAssetType(AssetType assetType);
}
