package com.dashboard.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateQuestionRequest {
    @NotBlank
    private String buyerName;

    @NotBlank
    private String text;

    private Long referencedProductId;
}
