package com.dashboard.api.dto;

import lombok.Builder;
import lombok.Getter;

@Getter @Builder
public class AuthIdentifyResponse {
    private String email;
    private String role;
    private String name;

    public static AuthIdentifyResponse seller(String email, String name) {
        return AuthIdentifyResponse.builder().email(email).role("SELLER").name(name).build();
    }

    public static AuthIdentifyResponse buyer(String email) {
        String name = email.substring(0, email.indexOf('@')).replaceAll("[._]", " ");
        name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        return AuthIdentifyResponse.builder().email(email).role("BUYER").name(name).build();
    }
}
