package com.dashboard.infrastructure.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class EmailNotificationChannel implements NotificationChannel {

    @Override
    public void send(NotificationMessage message) {
        log.info("[EMAIL NOTIFICATION] To: {} | Subject: {} | Body: {}",
                message.getRecipient(), message.getSubject(), message.getBody());
    }

    @Override
    public String getChannelName() {
        return "EMAIL";
    }
}
