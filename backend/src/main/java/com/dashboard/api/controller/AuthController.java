package com.dashboard.api.controller;

import com.dashboard.api.dto.AuthIdentifyRequest;
import com.dashboard.api.dto.AuthIdentifyResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Slf4j
public class AuthController {

    @PostMapping("/identify")
    public ResponseEntity<?> identify(@Valid @RequestBody AuthIdentifyRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        log.info("[API][POST /api/auth/identify] email={}", email);

        if (email.endsWith("@seller.com")) {
            String name = email.substring(0, email.indexOf('@')).replaceAll("[._]", " ");
            name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            return ResponseEntity.ok(AuthIdentifyResponse.seller(email, name));
        }

        if (email.endsWith("@buyer.com")) {
            return ResponseEntity.ok(AuthIdentifyResponse.buyer(email));
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "Invalid email domain. Use @seller.com or @buyer.com"));
    }
}
