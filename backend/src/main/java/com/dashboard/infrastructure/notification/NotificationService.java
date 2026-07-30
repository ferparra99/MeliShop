package com.dashboard.infrastructure.notification;

import com.dashboard.domain.model.Priority;
import com.dashboard.domain.model.Question;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final List<NotificationChannel> channels;

    public void notifyIfHighPriority(Question question) {
        if (question.getPriority() != Priority.HIGH && question.getPriority() != Priority.CRITICAL) {
            return;
        }

        String sellerEmail = question.getOrder().getSeller().getEmail();
        String sellerName = question.getOrder().getSeller().getName();

        String phoneNumber = question.getOrder().getSeller().getPhoneNumber();

        NotificationMessage message = NotificationMessage.builder()
                .recipient(sellerEmail)
                .phoneNumber(phoneNumber)
                .subject(String.format("[%s] High-priority question on order #%d",
                        question.getPriority(), question.getOrder().getId()))
                .body(String.format(
                        "Hello %s, buyer '%s' has a %s priority question on order #%d: \"%s\"",
                        sellerName,
                        question.getBuyerName(),
                        question.getPriority(),
                        question.getOrder().getId(),
                        question.getText()))
                .build();

        sendToAll(message);
    }

    private void sendToAll(NotificationMessage message) {
        channels.forEach(channel -> {
            try {
                channel.send(message);
            } catch (Exception e) {
                log.error("Failed to send notification via {}: {}", channel.getChannelName(), e.getMessage());
            }
        });
    }
}
