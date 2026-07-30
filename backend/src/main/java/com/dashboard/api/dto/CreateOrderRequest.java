package com.dashboard.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class CreateOrderRequest {

    @NotBlank
    private String buyerName;

    @NotBlank
    @Email
    private String buyerEmail;

    @NotEmpty
    @Valid
    private List<CreateOrderItem> items;
}
