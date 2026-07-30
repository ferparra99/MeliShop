package com.dashboard.infrastructure.notification;

public interface NotificationChannel {
    void send(NotificationMessage message);
    String getChannelName();
}
