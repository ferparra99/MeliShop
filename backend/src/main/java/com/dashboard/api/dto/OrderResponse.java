package com.dashboard.api.dto;

import com.dashboard.domain.model.Order;
import com.dashboard.domain.model.OrderStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class OrderResponse {
    private Long id;
    private String buyerName;
    private String buyerEmail;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private BigDecimal total;
    private int itemCount;
    private int openQuestions;
    private List<OrderItemResponse> items;

    public static OrderResponse from(Order order) {
        long openQ = order.getQuestions().stream()
                .filter(q -> q.getStatus() != com.dashboard.domain.model.QuestionStatus.RESOLVED)
                .count();

        return OrderResponse.builder()
                .id(order.getId())
                .buyerName(order.getBuyerName())
                .buyerEmail(order.getBuyerEmail())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .total(order.getTotal())
                .itemCount(order.getItems().size())
                .openQuestions((int) openQ)
                .items(order.getItems().stream().map(OrderItemResponse::from).toList())
                .build();
    }
}
