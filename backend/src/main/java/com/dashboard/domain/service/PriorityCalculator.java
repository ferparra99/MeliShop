package com.dashboard.domain.service;

import com.dashboard.domain.model.Order;
import com.dashboard.domain.model.Priority;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Scores questions on a 0-100 scale using four weighted signals:
 *
 *  1. Order value    (0–30 pts) — higher-value orders deserve faster attention
 *  2. Wait time      (0–30 pts) — questions left open longer accumulate urgency
 *  3. Keyword urgency(0–25 pts) — detects financially or emotionally charged words
 *  4. Order complexity(0–15 pts) — more line-items → more ambiguity risk
 *
 * Priority levels:
 *  CRITICAL  ≥ 75  → triggers notification
 *  HIGH      ≥ 50  → triggers notification
 *  MEDIUM    ≥ 25
 *  LOW        < 25
 */
@Component
@Slf4j
public class PriorityCalculator {

    private static final Map<String, Double> KEYWORD_SCORES = Map.ofEntries(
            Map.entry("refund", 25.0),
            Map.entry("reembolso", 25.0),
            Map.entry("urgent", 25.0),
            Map.entry("urgente", 25.0),
            Map.entry("fraud", 25.0),
            Map.entry("fraude", 25.0),
            Map.entry("damaged", 20.0),
            Map.entry("dañado", 20.0),
            Map.entry("broken", 20.0),
            Map.entry("roto", 20.0),
            Map.entry("defective", 20.0),
            Map.entry("defectuoso", 20.0),
            Map.entry("wrong", 15.0),
            Map.entry("equivocado", 15.0),
            Map.entry("missing", 15.0),
            Map.entry("faltante", 15.0),
            Map.entry("not received", 15.0),
            Map.entry("no llegó", 15.0),
            Map.entry("problem", 10.0),
            Map.entry("problema", 10.0),
            Map.entry("issue", 10.0),
            Map.entry("complaint", 10.0),
            Map.entry("queja", 10.0),
            Map.entry("help", 5.0),
            Map.entry("ayuda", 5.0)
    );

    public double calculate(String questionText, Order order, LocalDateTime now) {
        double orderValueScore = calculateOrderValueScore(order);
        double waitTimeScore = calculateWaitTimeScore(order.getCreatedAt(), now);
        double keywordScore = calculateKeywordScore(questionText);
        double complexityScore = calculateComplexityScore(order);

        double total = Math.min(orderValueScore + waitTimeScore + keywordScore + complexityScore, 100.0);
        log.debug("[PRIORITY][calculate] orderValue={} waitTime={} keyword={} complexity={} → total={}",
                String.format("%.1f", orderValueScore), String.format("%.1f", waitTimeScore),
                String.format("%.1f", keywordScore), String.format("%.1f", complexityScore),
                String.format("%.1f", total));
        return total;
    }

    public Priority toPriority(double score) {
        Priority p;
        if (score >= 75) p = Priority.CRITICAL;
        else if (score >= 50) p = Priority.HIGH;
        else if (score >= 25) p = Priority.MEDIUM;
        else p = Priority.LOW;
        log.debug("[PRIORITY][toPriority] {} → {}", String.format("%.1f", score), p);
        return p;
    }

    private double calculateOrderValueScore(Order order) {
        double total = order.getTotal().doubleValue();
        return Math.min(total * 0.15, 30.0);
    }

    private double calculateWaitTimeScore(LocalDateTime orderCreatedAt, LocalDateTime now) {
        long hoursSince = ChronoUnit.HOURS.between(orderCreatedAt, now);
        return Math.min(hoursSince * 0.5, 30.0);
    }

    private double calculateKeywordScore(String text) {
        if (text == null || text.isBlank()) return 0.0;
        String lower = text.toLowerCase();
        double score = KEYWORD_SCORES.entrySet().stream()
                .filter(e -> lower.contains(e.getKey()))
                .mapToDouble(Map.Entry::getValue)
                .max()
                .orElse(0.0);
        log.trace("[PRIORITY][keyword] text=\"{}\" → maxScore={}", text, String.format("%.1f", score));
        return score;
    }

    private double calculateComplexityScore(Order order) {
        int itemCount = order.getItems() != null ? order.getItems().size() : 0;
        return Math.min(itemCount * 3.0, 15.0);
    }
}
