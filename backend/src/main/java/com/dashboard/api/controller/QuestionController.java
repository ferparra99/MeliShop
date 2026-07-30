package com.dashboard.api.controller;

import com.dashboard.api.dto.CreateQuestionRequest;
import com.dashboard.api.dto.QuestionResponse;
import com.dashboard.api.dto.ReplyRequest;
import com.dashboard.domain.model.Order;
import com.dashboard.domain.model.Product;
import com.dashboard.domain.model.Question;
import com.dashboard.domain.repository.ProductRepository;
import com.dashboard.domain.service.OrderService;
import com.dashboard.domain.service.QuestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequiredArgsConstructor
@Slf4j
public class QuestionController {

    private final QuestionService questionService;
    private final OrderService orderService;
    private final ProductRepository productRepository;

    @GetMapping("/api/orders/{orderId}/questions")
    public List<QuestionResponse> getByOrder(@PathVariable Long orderId) {
        List<QuestionResponse> result = questionService.findByOrderId(orderId)
                .stream().map(QuestionResponse::from).toList();
        log.debug("[API][GET /api/orders/{}/questions] → {} questions", orderId, result.size());
        return result;
    }

    @PostMapping("/api/orders/{orderId}/questions")
    public ResponseEntity<QuestionResponse> createQuestion(
            @PathVariable Long orderId,
            @Valid @RequestBody CreateQuestionRequest request,
            @RequestHeader("X-User-Email") String authorEmail) {

        Order order = orderService.findById(orderId);
        Product referencedProduct = null;
        if (request.getReferencedProductId() != null) {
            referencedProduct = productRepository.findById(request.getReferencedProductId())
                    .orElseThrow(() -> new NoSuchElementException(
                            "Product not found: " + request.getReferencedProductId()));
        }

        Question question = questionService.create(order, referencedProduct,
                request.getBuyerName(), authorEmail, request.getText());
        log.info("[API][POST /api/orders/{}/questions] buyer={} → Created #{}", orderId, request.getBuyerName(), question.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(QuestionResponse.from(question));
    }

    @PostMapping("/api/questions/{id}/reply")
    public ResponseEntity<?> reply(
            @PathVariable Long id,
            @Valid @RequestBody ReplyRequest request,
            @RequestHeader("X-User-Email") String userEmail) {

        if (userEmail.toLowerCase().endsWith("@buyer.com")) {
            log.warn("[API][POST /api/questions/{}/reply] Forbidden — buyer tried to reply", id);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Buyers cannot reply to questions"));
        }

        Question question = questionService.reply(id, request.getText());
        log.info("[API][POST /api/questions/{}/reply] → RESOLVED", id);
        return ResponseEntity.ok(QuestionResponse.from(question));
    }

    @GetMapping("/api/questions/unresolved")
    public List<QuestionResponse> getUnresolved(@RequestParam Long sellerId) {
        List<QuestionResponse> result = questionService.findUnresolved(sellerId)
                .stream().map(QuestionResponse::from).toList();
        log.info("[API][GET /api/questions/unresolved] seller={} → {} questions", sellerId, result.size());
        return result;
    }
}
