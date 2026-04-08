package com.example.krakon.service;

import com.example.krakon.exception.TradingException;
import com.example.krakon.model.Portfolio;
import com.example.krakon.model.Position;
import com.example.krakon.model.Trade;
import com.example.krakon.model.enums.OrderType;
import com.example.krakon.repository.PortfolioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;

    public Portfolio getPortfolio(String userId) {
        return portfolioRepository.findByUserId(userId)
                .orElseGet(() -> createPortfolio(userId));
    }

    public Portfolio createPortfolio(String userId) {
        Portfolio portfolio = new Portfolio();
        portfolio.setUserId(userId);
        portfolio.setCashBalance(BigDecimal.valueOf(10000)); // default starting balance
        portfolio.setTotalValue(BigDecimal.valueOf(10000));
        portfolio.setTotalInvested(BigDecimal.ZERO);
        portfolio.setRealizedPnl(BigDecimal.ZERO);
        portfolio.setPositions(new ArrayList<>());
        portfolio.setCreatedAt(Instant.now());
        portfolio.setUpdatedAt(Instant.now());
        return portfolioRepository.save(portfolio);
    }

    public Portfolio deposit(String userId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new TradingException("Deposit amount must be positive", HttpStatus.BAD_REQUEST);
        }
        Portfolio portfolio = getPortfolio(userId);
        portfolio.setCashBalance(portfolio.getCashBalance().add(amount));
        portfolio.setTotalValue(portfolio.getTotalValue().add(amount));
        portfolio.setUpdatedAt(Instant.now());
        return portfolioRepository.save(portfolio);
    }

    public void applyTrade(Trade trade) {
        Portfolio portfolio = getPortfolio(trade.getUserId());

        if (trade.getTradeType() == OrderType.BUY) {
            applyBuy(portfolio, trade);
        } else {
            applySell(portfolio, trade);
        }

        portfolio.setUpdatedAt(Instant.now());
        portfolioRepository.save(portfolio);
    }

    private void applyBuy(Portfolio portfolio, Trade trade) {
        BigDecimal cost = trade.getTotalValue().add(trade.getFee());
        if (portfolio.getCashBalance().compareTo(cost) < 0) {
            throw new TradingException("Insufficient cash balance", HttpStatus.BAD_REQUEST);
        }

        portfolio.setCashBalance(portfolio.getCashBalance().subtract(cost));
        portfolio.setTotalInvested(portfolio.getTotalInvested().add(trade.getTotalValue()));

        Optional<Position> existing = portfolio.getPositions().stream()
                .filter(p -> p.getSymbol().equals(trade.getSymbol()))
                .findFirst();

        if (existing.isPresent()) {
            Position pos = existing.get();
            BigDecimal newQty = pos.getQuantity().add(trade.getQuantity());
            BigDecimal newAvgPrice = pos.getAverageBuyPrice().multiply(pos.getQuantity())
                    .add(trade.getPrice().multiply(trade.getQuantity()))
                    .divide(newQty, 8, RoundingMode.HALF_UP);
            pos.setQuantity(newQty);
            pos.setAverageBuyPrice(newAvgPrice);
            pos.setLastUpdated(Instant.now());
        } else {
            Position pos = new Position();
            pos.setSymbol(trade.getSymbol());
            pos.setAssetType(trade.getAssetType());
            pos.setQuantity(trade.getQuantity());
            pos.setAverageBuyPrice(trade.getPrice());
            pos.setCurrentPrice(trade.getPrice());
            pos.setLastUpdated(Instant.now());
            portfolio.getPositions().add(pos);
        }
    }

    private void applySell(Portfolio portfolio, Trade trade) {
        Position position = portfolio.getPositions().stream()
                .filter(p -> p.getSymbol().equals(trade.getSymbol()))
                .findFirst()
                .orElseThrow(() -> new TradingException("No position found for symbol: " + trade.getSymbol(), HttpStatus.BAD_REQUEST));

        if (position.getQuantity().compareTo(trade.getQuantity()) < 0) {
            throw new TradingException("Insufficient quantity to sell", HttpStatus.BAD_REQUEST);
        }

        BigDecimal proceeds = trade.getTotalValue().subtract(trade.getFee());
        BigDecimal costBasis = position.getAverageBuyPrice().multiply(trade.getQuantity());
        BigDecimal pnl = proceeds.subtract(costBasis);

        portfolio.setCashBalance(portfolio.getCashBalance().add(proceeds));
        portfolio.setRealizedPnl(portfolio.getRealizedPnl().add(pnl));
        portfolio.setTotalInvested(portfolio.getTotalInvested().subtract(costBasis));

        BigDecimal remaining = position.getQuantity().subtract(trade.getQuantity());
        if (remaining.compareTo(BigDecimal.ZERO) == 0) {
            portfolio.getPositions().remove(position);
        } else {
            position.setQuantity(remaining);
            position.setLastUpdated(Instant.now());
        }
    }
}
