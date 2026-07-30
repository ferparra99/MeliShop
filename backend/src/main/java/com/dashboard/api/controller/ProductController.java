package com.dashboard.api.controller;

import com.dashboard.api.dto.ProductResponse;
import com.dashboard.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductRepository productRepository;

    @GetMapping
    public List<ProductResponse> getBySeller(@RequestParam Long sellerId) {
        List<ProductResponse> result = productRepository.findBySellerId(sellerId).stream()
                .map(ProductResponse::from)
                .toList();
        log.debug("[API][GET /api/products] seller={} → {} products", sellerId, result.size());
        return result;
    }
}
