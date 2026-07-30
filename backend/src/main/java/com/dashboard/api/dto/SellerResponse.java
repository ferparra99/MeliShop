package com.dashboard.api.dto;

import com.dashboard.domain.model.Seller;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SellerResponse {
    private Long id;
    private String name;
    private String email;

    public static SellerResponse from(Seller seller) {
        return SellerResponse.builder()
                .id(seller.getId())
                .name(seller.getName())
                .email(seller.getEmail())
                .build();
    }
}
