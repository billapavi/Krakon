package com.example.krakon.service;

import com.example.krakon.exception.ResourceNotFoundException;
import com.example.krakon.exception.TradingException;
import com.example.krakon.model.Order;
import com.example.krakon.model.Trade;
import com.example.krakon.model.enums.OrderStatus;
import com.example.krakon.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final BigDecimal FEE_RATE = new BigDecimal("0.001"); // 0.1% trading fee

    private final OrderRepository orderRepository;
    private final TradeService tradeService;
    private final PortfolioService portfolioService;

    public Order placeOrder(String userId, Order order) {
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING);
        order.setFilledQuantity(BigDecimal.ZERO);
        order.setCreatedAt(Instant.now());
        order.setUpdatedAt(Instant.now());
        order.setSymbol(order.getSymbol().toUpperCase());

        Order saved = orderRepository.save(order);
        return executeOrder(saved);
    }

    private Order executeOrder(Order order) {
        BigDecimal totalValue = order.getPrice().multiply(order.getQuantity());
        BigDecimal fee = totalValue.multiply(FEE_RATE);

        Trade trade = new Trade();
        trade.setOrderId(order.getId());
        trade.setUserId(order.getUserId());
        trade.setSymbol(order.getSymbol());
        trade.setAssetType(order.getAssetType());
        trade.setTradeType(order.getOrderType());
        trade.setQuantity(order.getQuantity());
        trade.setPrice(order.getPrice());
        trade.setTotalValue(totalValue);
        trade.setFee(fee);
        trade.setExecutedAt(Instant.now());

        try {
            portfolioService.applyTrade(trade);
            tradeService.saveTrade(trade);

            order.setStatus(OrderStatus.FILLED);
            order.setFilledQuantity(order.getQuantity());
        } catch (TradingException ex) {
            order.setStatus(OrderStatus.REJECTED);
        }

        order.setUpdatedAt(Instant.now());
        return orderRepository.save(order);
    }

    public Order cancelOrder(String userId, String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!order.getUserId().equals(userId)) {
            throw new TradingException("Unauthorized to cancel this order", HttpStatus.FORBIDDEN);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new TradingException("Only PENDING orders can be cancelled", HttpStatus.BAD_REQUEST);
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(Instant.now());
        return orderRepository.save(order);
    }

    public List<Order> getOrdersByUser(String userId) {
        return orderRepository.findByUserId(userId);
    }

    public List<Order> getOrdersByUserAndStatus(String userId, OrderStatus status) {
        return orderRepository.findByUserIdAndStatus(userId, status);
    }

    public Order getOrderById(String id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }
}
