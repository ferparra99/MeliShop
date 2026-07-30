package com.dashboard.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReplyRequest {
    @NotBlank
    private String text;
}
