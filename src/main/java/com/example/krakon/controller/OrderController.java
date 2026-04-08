package com.example.krakon.controller;

import com.example.krakon.dto.OrderRequest;
import com.example.krakon.dto.OrderResponse;
import com.example.krakon.model.Order;
import com.example.krakon.model.enums.OrderStatus;
import com.example.krakon.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody OrderRequest request) {

        Order order = new Order();
        order.setSymbol(request.symbol());
        order.setAssetType(request.assetType());
        order.setOrderType(request.orderType());
        order.setQuantity(request.quantity());
        order.setPrice(request.price());

        Order placed = orderService.placeOrder(user.getUsername(), order);
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(placed));
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrders(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(required = false) OrderStatus status) {

        List<Order> orders = status != null
                ? orderService.getOrdersByUserAndStatus(user.getUsername(), status)
                : orderService.getOrdersByUser(user.getUsername());

        return ResponseEntity.ok(orders.stream().map(OrderResponse::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String id) {
        return ResponseEntity.ok(OrderResponse.from(orderService.getOrderById(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<OrderResponse> cancelOrder(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String id) {

        return ResponseEntity.ok(OrderResponse.from(orderService.cancelOrder(user.getUsername(), id)));
    }
}
