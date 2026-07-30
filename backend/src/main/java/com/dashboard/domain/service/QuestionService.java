package com.dashboard.domain.service;

import com.dashboard.domain.model.*;
import com.dashboard.domain.repository.QuestionRepository;
import com.dashboard.infrastructure.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final PriorityCalculator priorityCalculator;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<Question> findByOrderId(Long orderId) {
        List<Question> result = questionRepository.findByOrderId(orderId);
        log.debug("[QUESTION][findByOrderId] order={} → {} questions", orderId, result.size());
        return result;
    }

    @Transactional(readOnly = true)
    public List<Question> findUnresolved(Long sellerId) {
        List<Question> result = questionRepository.findUnresolvedBySellerId(sellerId);
        log.info("[QUESTION][findUnresolved] seller={} → {} unresolved", sellerId, result.size());
        return result;
    }

    @Transactional
    public Question create(Order order, Product referencedProduct, String buyerName, String authorEmail, String text) {
        LocalDateTime now = LocalDateTime.now();
        double score = priorityCalculator.calculate(text, order, now);
        Priority priority = priorityCalculator.toPriority(score);

        Question question = Question.builder()
                .order(order)
                .referencedProduct(referencedProduct)
                .buyerName(buyerName)
                .authorEmail(authorEmail)
                .text(text)
                .status(QuestionStatus.OPEN)
                .priority(priority)
                .priorityScore(score)
                .createdAt(now)
                .build();

        Question saved = questionRepository.save(question);
        log.info("[QUESTION][create] Created #{} | order={} | buyer={} | priority={} ({})",
                saved.getId(), order.getId(), buyerName, priority, String.format("%.1f", score));
        notificationService.notifyIfHighPriority(saved);
        return saved;
    }

    @Transactional
    public Question reply(Long questionId, String replyText) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NoSuchElementException("Question not found: " + questionId));

        if (question.getStatus() == QuestionStatus.RESOLVED) {
            log.warn("[QUESTION][reply] Rejected — #{} already RESOLVED", questionId);
            throw new IllegalStateException("Cannot reply to an already resolved question");
        }

        if (question.getAnswer() != null) {
            question.getAnswer().setText(replyText);
            question.getAnswer().setAnsweredAt(LocalDateTime.now());
        } else {
            Answer answer = Answer.builder()
                    .question(question)
                    .text(replyText)
                    .answeredAt(LocalDateTime.now())
                    .build();
            question.setAnswer(answer);
        }

        question.setStatus(QuestionStatus.RESOLVED);
        Question saved = questionRepository.save(question);
        log.info("[QUESTION][reply] #{} → RESOLVED", questionId);
        return saved;
    }

    @Transactional
    public Question updateStatus(Long questionId, QuestionStatus newStatus) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NoSuchElementException("Question not found: " + questionId));
        QuestionStatus oldStatus = question.getStatus();
        question.setStatus(newStatus);
        Question saved = questionRepository.save(question);
        log.info("[QUESTION][updateStatus] #{}: {} → {}", questionId, oldStatus, newStatus);
        return saved;
    }
}
