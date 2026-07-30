package com.dashboard.infrastructure.notification;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationMessage {
    private final String recipient;
    private final String phoneNumber;
    private final String subject;
    private final String body;
}
