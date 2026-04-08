package com.example.krakon.repository;

import com.example.krakon.model.Trade;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface TradeRepository extends MongoRepository<Trade, String> {

    List<Trade> findByUserId(String userId);

    List<Trade> findByUserIdAndSymbol(String userId, String symbol);

    List<Trade> findByUserIdAndExecutedAtBetween(String userId, Instant from, Instant to);
}
