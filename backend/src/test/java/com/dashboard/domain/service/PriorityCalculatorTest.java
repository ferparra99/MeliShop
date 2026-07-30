package com.dashboard.domain.service;

import com.dashboard.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class PriorityCalculatorTest {

    private PriorityCalculator calculator;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        calculator = new PriorityCalculator();
        now = LocalDateTime.now();
    }

    private Order buildOrder(double total, LocalDateTime createdAt, int itemCount) {
        Seller seller = Seller.builder().id(1L).name("Seller").email("s@s.com").build();
        Order order = Order.builder()
                .id(1L)
                .seller(seller)
                .buyerName("Buyer")
                .buyerEmail("buyer@test.com")
                .status(OrderStatus.DELIVERED)
                .createdAt(createdAt)
                .build();
        Product product = Product.builder().id(1L).name("Item").seller(seller).build();
        for (int i = 0; i < itemCount; i++) {
            BigDecimal perItem = itemCount == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(total / itemCount);
            order.getItems().add(OrderItem.builder()
                    .id((long) i).order(order).product(product)
                    .quantity(1).unitPrice(perItem).build());
        }
        return order;
    }

    @Test
    void lowPriorityWhenScoreBelow25() {
        Order order = buildOrder(10, now.minusHours(1), 1);
        double score = calculator.calculate("hello", order, now);
        assertThat(calculator.toPriority(score)).isEqualTo(Priority.LOW);
    }

    @Test
    void mediumPriorityWithModerateScore() {
        Order order = buildOrder(50, now.minusHours(10), 2);
        double score = calculator.calculate("I have a problem with the order", order, now);
        assertThat(score).isBetween(25.0, 74.9);
        assertThat(calculator.toPriority(score)).isIn(Priority.MEDIUM, Priority.HIGH);
    }

    @Test
    void criticalPriorityForHighValueUrgentOldQuestion() {
        Order order = buildOrder(500, now.minusDays(5), 4);
        double score = calculator.calculate("urgent refund required", order, now);
        assertThat(score).isGreaterThanOrEqualTo(75.0);
        assertThat(calculator.toPriority(score)).isEqualTo(Priority.CRITICAL);
    }

    @Test
    void highPriorityForUrgentKeyword() {
        Order order = buildOrder(200, now.minusHours(30), 2);
        double score = calculator.calculate("urgent delivery problem", order, now);
        assertThat(calculator.toPriority(score)).isIn(Priority.HIGH, Priority.CRITICAL);
    }

    @Test
    void scoreCappedAt100() {
        Order order = buildOrder(99999, now.minusDays(100), 10);
        double score = calculator.calculate("urgent refund broken damaged", order, now);
        assertThat(score).isLessThanOrEqualTo(100.0);
    }

    @Test
    void nullTextReturnsZeroKeywordScore() {
        Order order = buildOrder(0, now, 0);
        double score = calculator.calculate(null, order, now);
        assertThat(score).isEqualTo(0.0);
    }

    @Test
    void blankTextReturnsZeroKeywordScore() {
        Order order = buildOrder(0, now, 0);
        double score = calculator.calculate("  ", order, now);
        assertThat(score).isEqualTo(0.0);
    }

    @Test
    void refundKeywordGivesHigherScoreThanHelpKeyword() {
        Order order = buildOrder(100, now.minusHours(5), 1);
        double refundScore = calculator.calculate("I want a refund", order, now);
        double helpScore = calculator.calculate("I need help", order, now);
        assertThat(refundScore).isGreaterThan(helpScore);
    }

    @Test
    void spanishKeywordsWork() {
        Order order = buildOrder(0, now, 0);
        double noKeywordScore = calculator.calculate("tengo una consulta", order, now);
        double spanishKeywordScore = calculator.calculate("necesito un reembolso urgente", order, now);
        // Spanish keywords should yield a higher score than generic text
        assertThat(spanishKeywordScore).isGreaterThan(noKeywordScore);
        assertThat(spanishKeywordScore).isGreaterThanOrEqualTo(25.0);
    }

    @Test
    void orderValueScoreMaxCappedAt30() {
        Order order1 = buildOrder(200, now, 0);
        Order order2 = buildOrder(99999, now, 0);
        double score1 = calculator.calculate("", order1, now);
        double score2 = calculator.calculate("", order2, now);
        assertThat(score2 - score1).isLessThanOrEqualTo(30.0);
    }

    @Test
    void waitTimeScoreMaxCappedAt30() {
        Order oldOrder = buildOrder(0, now.minusDays(365), 0);
        Order newOrder = buildOrder(0, now.minusHours(1), 0);
        double oldScore = calculator.calculate("", oldOrder, now);
        double newScore = calculator.calculate("", newOrder, now);
        assertThat(oldScore - newScore).isLessThanOrEqualTo(30.0);
    }

    @Test
    void complexityScoreMaxCappedAt15() {
        Order order5items = buildOrder(0, now, 5);
        Order order100items = buildOrder(0, now, 100);
        double score5 = calculator.calculate("", order5items, now);
        double score100 = calculator.calculate("", order100items, now);
        assertThat(score100 - score5).isLessThanOrEqualTo(15.0);
    }

    @Test
    void toPriorityMediumBoundary() {
        assertThat(calculator.toPriority(25.0)).isEqualTo(Priority.MEDIUM);
        assertThat(calculator.toPriority(24.9)).isEqualTo(Priority.LOW);
    }

    @Test
    void toPriorityHighBoundary() {
        assertThat(calculator.toPriority(50.0)).isEqualTo(Priority.HIGH);
        assertThat(calculator.toPriority(49.9)).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void toPriorityCriticalBoundary() {
        assertThat(calculator.toPriority(75.0)).isEqualTo(Priority.CRITICAL);
        assertThat(calculator.toPriority(74.9)).isEqualTo(Priority.HIGH);
    }
}
