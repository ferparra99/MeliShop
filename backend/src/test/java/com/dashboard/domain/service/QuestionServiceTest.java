package com.dashboard.domain.service;

import com.dashboard.domain.model.*;
import com.dashboard.domain.repository.QuestionRepository;
import com.dashboard.infrastructure.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private PriorityCalculator priorityCalculator;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private QuestionService questionService;

    private Order order;
    private Question question;

    @BeforeEach
    void setUp() {
        Seller seller = Seller.builder().id(1L).name("Seller").email("s@s.com").build();
        order = Order.builder()
                .id(1L)
                .seller(seller)
                .buyerName("Alice")
                .buyerEmail("alice@test.com")
                .status(OrderStatus.DELIVERED)
                .createdAt(LocalDateTime.now().minusDays(10))
                .build();

        question = Question.builder()
                .id(1L)
                .order(order)
                .buyerName("Alice")
                .text("I need a refund")
                .status(QuestionStatus.OPEN)
                .priority(Priority.HIGH)
                .priorityScore(60.0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void findByOrderIdDelegatesToRepository() {
        when(questionRepository.findByOrderId(1L)).thenReturn(List.of(question));

        List<Question> result = questionService.findByOrderId(1L);

        assertThat(result).hasSize(1);
        verify(questionRepository).findByOrderId(1L);
    }

    @Test
    void findUnresolvedDelegatesToRepository() {
        when(questionRepository.findUnresolvedBySellerId(1L)).thenReturn(List.of(question));

        List<Question> result = questionService.findUnresolved(1L);

        assertThat(result).hasSize(1);
        verify(questionRepository).findUnresolvedBySellerId(1L);
    }

    @Test
    void createSavesQuestionAndNotifies() {
        when(priorityCalculator.calculate(anyString(), any(), any())).thenReturn(60.0);
        when(priorityCalculator.toPriority(60.0)).thenReturn(Priority.HIGH);
        when(questionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Question result = questionService.create(order, null, "Alice", "alice@test.com", "I need a refund");

        assertThat(result.getStatus()).isEqualTo(QuestionStatus.OPEN);
        assertThat(result.getPriority()).isEqualTo(Priority.HIGH);
        verify(notificationService).notifyIfHighPriority(result);
    }

    @Test
    void createWithReferencedProductSetsIt() {
        Product product = Product.builder().id(5L).name("Laptop").build();
        when(priorityCalculator.calculate(anyString(), any(), any())).thenReturn(30.0);
        when(priorityCalculator.toPriority(30.0)).thenReturn(Priority.MEDIUM);
        when(questionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Question result = questionService.create(order, product, "Alice", "alice@test.com", "Question about laptop");

        assertThat(result.getReferencedProduct()).isEqualTo(product);
    }

    @Test
    void replyResolvesQuestionAndSetsAnswer() {
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(questionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Question result = questionService.reply(1L, "We will process your refund.");

        assertThat(result.getStatus()).isEqualTo(QuestionStatus.RESOLVED);
        assertThat(result.getAnswer()).isNotNull();
        assertThat(result.getAnswer().getText()).isEqualTo("We will process your refund.");
    }

    @Test
    void replyThrowsWhenQuestionAlreadyResolved() {
        question.setStatus(QuestionStatus.RESOLVED);
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));

        assertThatThrownBy(() -> questionService.reply(1L, "Another reply"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("resolved");
    }

    @Test
    void replyUpdatesExistingAnswer() {
        Answer existingAnswer = Answer.builder()
                .id(10L).question(question).text("Old answer")
                .answeredAt(LocalDateTime.now().minusHours(1)).build();
        question.setAnswer(existingAnswer);
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(questionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Question result = questionService.reply(1L, "Updated answer");

        assertThat(result.getAnswer().getText()).isEqualTo("Updated answer");
    }

    @Test
    void replyThrowsWhenQuestionNotFound() {
        when(questionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> questionService.reply(99L, "text"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void updateStatusChangesStatus() {
        when(questionRepository.findById(1L)).thenReturn(Optional.of(question));
        when(questionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Question result = questionService.updateStatus(1L, QuestionStatus.IN_PROGRESS);

        assertThat(result.getStatus()).isEqualTo(QuestionStatus.IN_PROGRESS);
    }

    @Test
    void updateStatusThrowsWhenNotFound() {
        when(questionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> questionService.updateStatus(99L, QuestionStatus.RESOLVED))
                .isInstanceOf(NoSuchElementException.class);
    }
}
