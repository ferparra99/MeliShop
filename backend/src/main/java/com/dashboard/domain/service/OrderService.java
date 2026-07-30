package com.dashboard.domain.service;

import com.dashboard.domain.model.Order;
import com.dashboard.domain.model.OrderItem;
import com.dashboard.domain.model.OrderStatus;
import com.dashboard.domain.model.Product;
import com.dashboard.domain.model.Seller;
import com.dashboard.domain.repository.OrderRepository;
import com.dashboard.domain.repository.ProductRepository;
import com.dashboard.domain.repository.SellerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.NEW, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private final OrderRepository orderRepository;
    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;

    @Transactional
    public Order createOrder(Long sellerId, String buyerName, String buyerEmail,
                             List<OrderItemRequest> items) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new NoSuchElementException("Seller not found: " + sellerId));

        Order order = Order.builder()
                .seller(seller)
                .buyerName(buyerName)
                .buyerEmail(buyerEmail)
                .status(OrderStatus.NEW)
                .createdAt(LocalDateTime.now())
                .build();

        for (OrderItemRequest req : items) {
            Product product = productRepository.findById(req.productId())
                    .orElseThrow(() -> new NoSuchElementException("Product not found: " + req.productId()));

            OrderItem item = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(req.quantity())
                    .unitPrice(product.getBasePrice())
                    .build();
            order.getItems().add(item);
        }

        Order saved = orderRepository.save(order);
        log.info("[ORDER][createOrder] Created #{} | seller={} ({}) | buyer={} | items={} | ${}",
                saved.getId(), sellerId, seller.getName(), buyerName, items.size(),
                String.format("%.2f", saved.getTotal()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Order> findOrders(Long sellerId, OrderStatus status,
                                  LocalDateTime dateFrom, LocalDateTime dateTo, String buyer) {
        List<Order> result = orderRepository.findWithFilters(sellerId, status, dateFrom, dateTo, buyer);
        log.debug("[ORDER][findOrders] seller={} | status={} | buyer={} | dates={}–{} → {} results",
                sellerId, status, buyer, dateFrom, dateTo, result.size());
        return result;
    }

    @Transactional(readOnly = true)
    public List<Order> findOrdersByEmail(String email, OrderStatus status,
                                          LocalDateTime dateFrom, LocalDateTime dateTo) {
        List<Order> result = orderRepository.findByBuyerEmailWithFilters(email, status, dateFrom, dateTo);
        log.debug("[ORDER][findOrdersByEmail] email={} | status={} | dates={}–{} → {} results",
                email, status, dateFrom, dateTo, result.size());
        return result;
    }

    @Transactional(readOnly = true)
    public Order findById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Order not found: " + id));
        log.debug("[ORDER][findById] Fetched #{}", id);
        return order;
    }

    @Transactional
    public Order updateStatus(Long orderId, OrderStatus newStatus) {
        Order order = findById(orderId);
        OrderStatus oldStatus = order.getStatus();
        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(oldStatus, Set.of());
        if (!allowed.contains(newStatus)) {
            log.warn("[ORDER][updateStatus] Rejected — #{}: {} → {} (invalid transition)", orderId, oldStatus, newStatus);
            throw new IllegalStateException(
                    String.format("Cannot transition from %s to %s", oldStatus, newStatus));
        }
        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);
        log.info("[ORDER][updateStatus] #{}: {} → {}", orderId, oldStatus, newStatus);
        return saved;
    }

    public Map<OrderStatus, Set<OrderStatus>> getValidTransitions() {
        return VALID_TRANSITIONS;
    }

    public record OrderItemRequest(Long productId, Integer quantity) {}
}
