package com.example.krakon.service;

import com.example.krakon.exception.ResourceNotFoundException;
import com.example.krakon.model.Trade;
import com.example.krakon.repository.TradeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TradeService {

    private final TradeRepository tradeRepository;

    public List<Trade> getTradesByUser(String userId) {
        return tradeRepository.findByUserId(userId);
    }

    public List<Trade> getTradesByUserAndSymbol(String userId, String symbol) {
        return tradeRepository.findByUserIdAndSymbol(userId, symbol.toUpperCase());
    }

    public List<Trade> getTradesByUserInRange(String userId, Instant from, Instant to) {
        return tradeRepository.findByUserIdAndExecutedAtBetween(userId, from, to);
    }

    public Trade getTradeById(String id) {
        return tradeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trade", id));
    }

    public Trade saveTrade(Trade trade) {
        return tradeRepository.save(trade);
    }
}
