package com.dashboard.api.dto;

import com.dashboard.domain.model.Answer;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AnswerResponse {
    private Long id;
    private String text;
    private LocalDateTime answeredAt;

    public static AnswerResponse from(Answer answer) {
        if (answer == null) return null;
        return AnswerResponse.builder()
                .id(answer.getId())
                .text(answer.getText())
                .answeredAt(answer.getAnsweredAt())
                .build();
    }
}
