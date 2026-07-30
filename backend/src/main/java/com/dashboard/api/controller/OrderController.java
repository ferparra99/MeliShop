package com.dashboard.api.controller;

import com.dashboard.api.dto.CreateOrderRequest;
import com.dashboard.api.dto.OrderResponse;
import com.dashboard.api.dto.UpdateStatusRequest;
import com.dashboard.domain.model.Order;
import com.dashboard.domain.model.OrderStatus;
import com.dashboard.domain.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    public List<OrderResponse> getOrders(
            @RequestParam(required = false) Long sellerId,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String buyer) {

        LocalDateTime from = dateFrom != null ? dateFrom.atStartOfDay() : null;
        LocalDateTime to = dateTo != null ? dateTo.atTime(23, 59, 59) : null;

        List<OrderResponse> result;
        if (email != null && email.toLowerCase().endsWith("@buyer.com")) {
            result = orderService.findOrdersByEmail(email, status, from, to)
                    .stream().map(OrderResponse::from).toList();
        } else {
            result = orderService.findOrders(sellerId != null ? sellerId : 1L, status, from, to, buyer)
                    .stream().map(OrderResponse::from).toList();
        }

        log.info("[API][GET /api/orders] seller={} | email={} | status={} | buyer={} | dates={}–{} → {} orders",
                sellerId, email, status, buyer, dateFrom, dateTo, result.size());
        return result;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestParam Long sellerId,
            @Valid @RequestBody CreateOrderRequest request) {
        List<OrderService.OrderItemRequest> items = request.getItems().stream()
                .map(i -> new OrderService.OrderItemRequest(i.getProductId(), i.getQuantity()))
                .collect(Collectors.toList());
        Order order = orderService.createOrder(sellerId, request.getBuyerName(), request.getBuyerEmail(), items);
        log.info("[API][POST /api/orders] seller={} | buyer={} | items={} → Created #{}",
                sellerId, request.getBuyerName(), items.size(), order.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(order));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable Long id) {
        Order order = orderService.findById(id);
        log.debug("[API][GET /api/orders/{}] → seller={}, buyer={}", id, order.getSeller().getId(), order.getBuyerName());
        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            @RequestHeader("X-User-Email") String userEmail) {

        if (userEmail.toLowerCase().endsWith("@buyer.com") && request.getStatus() != OrderStatus.CANCELLED) {
            log.warn("[API][PATCH /api/orders/{}/status] Forbidden — buyer tried {}", id, request.getStatus());
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Buyers can only cancel orders"));
        }

        Order updated = orderService.updateStatus(id, request.getStatus());
        log.info("[API][PATCH /api/orders/{}/status] → {}", id, request.getStatus());
        return ResponseEntity.ok(OrderResponse.from(updated));
    }

    @GetMapping("/statuses")
    public Map<OrderStatus, Set<OrderStatus>> getValidTransitions() {
        log.debug("[API][GET /api/orders/statuses]");
        return orderService.getValidTransitions();
    }
}
