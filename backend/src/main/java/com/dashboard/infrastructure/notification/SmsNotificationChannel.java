package com.dashboard.infrastructure.notification;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SmsNotificationChannel implements NotificationChannel {

    private final String accountSid;
    private final String authToken;
    private final String fromNumber;

    public SmsNotificationChannel(
            @Value("${twilio.account-sid}") String accountSid,
            @Value("${twilio.auth-token}") String authToken,
            @Value("${twilio.from-number}") String fromNumber) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
    }

    @PostConstruct
    public void init() {
        if (!accountSid.isBlank() && !authToken.isBlank()) {
            Twilio.init(accountSid, authToken);
            log.info("[SMS] Twilio initialized");
        }
    }

    @Override
    public void send(NotificationMessage message) {
        if (accountSid.isBlank() || fromNumber.isBlank()) {
            log.warn("[SMS] Twilio not configured — skipping");
            return;
        }
        String to = message.getPhoneNumber() != null ? message.getPhoneNumber() : message.getRecipient();
        try {
            Message.creator(
                    new PhoneNumber(to),
                    new PhoneNumber(fromNumber),
                    message.getBody()
            ).create();
            log.info("[SMS] Sent to {}", to);
        } catch (Exception e) {
            log.error("[SMS] Failed: {}", e.getMessage());
        }
    }

    @Override
    public String getChannelName() {
        return "SMS";
    }
}
