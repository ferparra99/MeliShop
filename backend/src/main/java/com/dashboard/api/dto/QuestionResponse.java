package com.dashboard.api.dto;

import com.dashboard.domain.model.Priority;
import com.dashboard.domain.model.Question;
import com.dashboard.domain.model.QuestionStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class QuestionResponse {
    private Long id;
    private Long orderId;
    private Long referencedProductId;
    private String referencedProductName;
    private String buyerName;
    private String authorEmail;
    private String text;
    private QuestionStatus status;
    private Priority priority;
    private Double priorityScore;
    private LocalDateTime createdAt;
    private AnswerResponse answer;

    public static QuestionResponse from(Question q) {
        return QuestionResponse.builder()
                .id(q.getId())
                .orderId(q.getOrder().getId())
                .referencedProductId(q.getReferencedProduct() != null ? q.getReferencedProduct().getId() : null)
                .referencedProductName(q.getReferencedProduct() != null ? q.getReferencedProduct().getName() : null)
                .buyerName(q.getBuyerName())
                .authorEmail(q.getAuthorEmail())
                .text(q.getText())
                .status(q.getStatus())
                .priority(q.getPriority())
                .priorityScore(q.getPriorityScore())
                .createdAt(q.getCreatedAt())
                .answer(AnswerResponse.from(q.getAnswer()))
                .build();
    }
}
