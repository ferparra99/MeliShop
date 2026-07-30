package com.dashboard.api.controller;

import com.dashboard.api.dto.SellerResponse;
import com.dashboard.domain.repository.SellerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sellers")
@RequiredArgsConstructor
@Slf4j
public class SellerController {

    private final SellerRepository sellerRepository;

    @GetMapping
    public List<SellerResponse> getAll() {
        List<SellerResponse> result = sellerRepository.findAll().stream()
                .map(SellerResponse::from)
                .toList();
        log.debug("[API][GET /api/sellers] → {} sellers", result.size());
        return result;
    }
}
