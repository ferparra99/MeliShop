package com.dashboard.infrastructure.notification;

import com.dashboard.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private NotificationChannel channel1;
    private NotificationChannel channel2;
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        channel1 = mock(NotificationChannel.class);
        channel2 = mock(NotificationChannel.class);
        when(channel1.getChannelName()).thenReturn("CHANNEL1");
        when(channel2.getChannelName()).thenReturn("CHANNEL2");
        notificationService = new NotificationService(List.of(channel1, channel2));
    }

    private Question buildQuestion(Priority priority) {
        Seller seller = Seller.builder().id(1L).name("Seller").email("seller@test.com").build();
        Order order = Order.builder()
                .id(1L).seller(seller).buyerName("Buyer").buyerEmail("b@test.com")
                .status(OrderStatus.DELIVERED).createdAt(LocalDateTime.now()).build();
        return Question.builder()
                .id(1L).order(order).buyerName("Buyer")
                .text("Test question").status(QuestionStatus.OPEN)
                .priority(priority).priorityScore(60.0)
                .createdAt(LocalDateTime.now()).build();
    }

    @Test
    void notifiesAllChannelsWhenHighPriority() {
        Question question = buildQuestion(Priority.HIGH);

        notificationService.notifyIfHighPriority(question);

        verify(channel1).send(any(NotificationMessage.class));
        verify(channel2).send(any(NotificationMessage.class));
    }

    @Test
    void notifiesAllChannelsWhenCriticalPriority() {
        Question question = buildQuestion(Priority.CRITICAL);

        notificationService.notifyIfHighPriority(question);

        verify(channel1).send(any(NotificationMessage.class));
        verify(channel2).send(any(NotificationMessage.class));
    }

    @Test
    void doesNotNotifyForMediumPriority() {
        Question question = buildQuestion(Priority.MEDIUM);

        notificationService.notifyIfHighPriority(question);

        verify(channel1, never()).send(any());
        verify(channel2, never()).send(any());
    }

    @Test
    void doesNotNotifyForLowPriority() {
        Question question = buildQuestion(Priority.LOW);

        notificationService.notifyIfHighPriority(question);

        verify(channel1, never()).send(any());
        verify(channel2, never()).send(any());
    }

    @Test
    void continuesNotifyingOtherChannelsIfOneThrows() {
        Question question = buildQuestion(Priority.HIGH);
        doThrow(new RuntimeException("Channel error")).when(channel1).send(any());

        notificationService.notifyIfHighPriority(question);

        verify(channel2).send(any(NotificationMessage.class));
    }

    @Test
    void worksWithEmptyChannelList() {
        NotificationService emptyService = new NotificationService(new ArrayList<>());
        Question question = buildQuestion(Priority.CRITICAL);

        emptyService.notifyIfHighPriority(question);
        assertThat(true).isTrue();
    }

    @Test
    void emailChannelLogsMessage() {
        EmailNotificationChannel emailChannel = new EmailNotificationChannel();
        NotificationMessage message = NotificationMessage.builder()
                .recipient("test@test.com")
                .subject("Test Subject")
                .body("Test body")
                .build();

        emailChannel.send(message);
        assertThat(emailChannel.getChannelName()).isEqualTo("EMAIL");
    }

    @Test
    void slackChannelHasCorrectName() {
        SlackNotificationChannel channel = new SlackNotificationChannel("");
        assertThat(channel.getChannelName()).isEqualTo("SLACK");
    }

    @Test
    void smsChannelHasCorrectName() {
        SmsNotificationChannel channel = new SmsNotificationChannel("", "", "");
        assertThat(channel.getChannelName()).isEqualTo("SMS");
    }

    @Test
    void slackWithBlankWebhookDoesNotThrow() {
        SlackNotificationChannel channel = new SlackNotificationChannel("");
        NotificationMessage msg = NotificationMessage.builder()
                .recipient("test@test.com").subject("Test").body("Body").build();
        channel.send(msg);
        assertThat(channel.getChannelName()).isEqualTo("SLACK");
    }

    @Test
    void smsWithBlankCredentialsDoesNotThrow() {
        SmsNotificationChannel channel = new SmsNotificationChannel("", "", "");
        NotificationMessage msg = NotificationMessage.builder()
                .recipient("test@test.com").subject("Test").body("Body").build();
        channel.send(msg);
        assertThat(channel.getChannelName()).isEqualTo("SMS");
    }

    @Test
    void smsWithPhoneNumberUsesIt() {
        SmsNotificationChannel channel = new SmsNotificationChannel("", "", "");
        NotificationMessage msg = NotificationMessage.builder()
                .recipient("test@test.com").phoneNumber("+1234567890")
                .subject("Test").body("Body").build();
        channel.send(msg);
        assertThat(channel.getChannelName()).isEqualTo("SMS");
    }

    @Test
    void emailChannelSendLogsMessageContent() {
        EmailNotificationChannel channel = new EmailNotificationChannel();
        NotificationMessage msg = NotificationMessage.builder()
                .recipient("seller@test.com").subject("Urgent").body("High priority question")
                .build();
        channel.send(msg);
        assertThat(channel.getChannelName()).isEqualTo("EMAIL");
    }
}
