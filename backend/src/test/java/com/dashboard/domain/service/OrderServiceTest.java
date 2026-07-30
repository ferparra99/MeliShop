package com.dashboard.domain.service;

import com.dashboard.domain.model.*;
import com.dashboard.domain.repository.OrderRepository;
import com.dashboard.domain.repository.ProductRepository;
import com.dashboard.domain.repository.SellerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private SellerRepository sellerRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private Seller seller;
    private Order order;

    @BeforeEach
    void setUp() {
        seller = Seller.builder().id(1L).name("Seller").email("s@s.com").build();
        order = Order.builder()
                .id(1L)
                .seller(seller)
                .buyerName("Alice")
                .buyerEmail("alice@test.com")
                .status(OrderStatus.NEW)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void findOrdersDelegatesToRepository() {
        when(orderRepository.findWithFilters(any(), any(), any(), any(), any()))
                .thenReturn(List.of(order));

        List<Order> result = orderService.findOrders(1L, null, null, null, null);

        assertThat(result).hasSize(1);
        verify(orderRepository).findWithFilters(1L, null, null, null, null);
    }

    @Test
    void findOrdersByEmailDelegatesToRepository() {
        when(orderRepository.findByBuyerEmailWithFilters(any(), any(), any(), any()))
                .thenReturn(List.of(order));

        List<Order> result = orderService.findOrdersByEmail("buyer@test.com", null, null, null);

        assertThat(result).hasSize(1);
        verify(orderRepository).findByBuyerEmailWithFilters("buyer@test.com", null, null, null);
    }

    @Test
    void findOrdersByEmailWithStatusFilter() {
        when(orderRepository.findByBuyerEmailWithFilters(eq("buyer@test.com"), eq(OrderStatus.DELIVERED), any(), any()))
                .thenReturn(List.of(order));

        List<Order> result = orderService.findOrdersByEmail("buyer@test.com", OrderStatus.DELIVERED, null, null);

        assertThat(result).hasSize(1);
        verify(orderRepository).findByBuyerEmailWithFilters("buyer@test.com", OrderStatus.DELIVERED, null, null);
    }

    @Test
    void findByIdReturnsOrderWhenFound() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Order result = orderService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void findByIdThrowsWhenNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(99L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("99");
    }

    @Test
    void updateStatusAllowsValidTransition() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Order result = orderService.updateStatus(1L, OrderStatus.CONFIRMED);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(orderRepository).save(order);
    }

    @Test
    void updateStatusRejectsInvalidTransition() {
        order.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.NEW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DELIVERED");
    }

    @Test
    void updateStatusFromNewToCancelledIsAllowed() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Order result = orderService.updateStatus(1L, OrderStatus.CANCELLED);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void updateStatusFromCancelledIsNeverAllowed() {
        order.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.NEW))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void getValidTransitionsIsComplete() {
        var transitions = orderService.getValidTransitions();

        assertThat(transitions).containsKeys(
                OrderStatus.NEW, OrderStatus.CONFIRMED, OrderStatus.PROCESSING,
                OrderStatus.SHIPPED, OrderStatus.DELIVERED, OrderStatus.CANCELLED);
    }

    // ── createOrder ──

    @Test
    void createOrderSuccessfully() {
        Product product = Product.builder().id(1L).name("Laptop").basePrice(new BigDecimal("999.99")).build();
        when(sellerRepository.findById(1L)).thenReturn(Optional.of(seller));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(1L, "Buyer", "buyer@test.com",
                List.of(new OrderService.OrderItemRequest(1L, 2)));

        assertThat(result.getBuyerName()).isEqualTo("Buyer");
        assertThat(result.getBuyerEmail()).isEqualTo("buyer@test.com");
        assertThat(result.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getTotal()).isEqualByComparingTo(new BigDecimal("1999.98"));
        verify(orderRepository).save(any());
    }

    @Test
    void createOrderThrowsWhenSellerNotFound() {
        when(sellerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.createOrder(99L, "B", "b@t.com", List.of()))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("Seller not found");
    }

    @Test
    void createOrderThrowsWhenProductNotFound() {
        when(sellerRepository.findById(1L)).thenReturn(Optional.of(seller));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.createOrder(1L, "B", "b@t.com",
                List.of(new OrderService.OrderItemRequest(99L, 1))))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    void createOrderWithMultipleItems() {
        Product p1 = Product.builder().id(1L).name("A").basePrice(new BigDecimal("10.00")).build();
        Product p2 = Product.builder().id(2L).name("B").basePrice(new BigDecimal("20.00")).build();
        when(sellerRepository.findById(1L)).thenReturn(Optional.of(seller));
        when(productRepository.findById(1L)).thenReturn(Optional.of(p1));
        when(productRepository.findById(2L)).thenReturn(Optional.of(p2));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(1L, "B", "b@t.com",
                List.of(new OrderService.OrderItemRequest(1L, 3), new OrderService.OrderItemRequest(2L, 2)));

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getTotal()).isEqualByComparingTo(new BigDecimal("70.00"));
    }
}
