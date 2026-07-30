package com.dashboard.infrastructure.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
@Slf4j
public class SlackNotificationChannel implements NotificationChannel {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String webhookUrl;

    public SlackNotificationChannel(
            @Value("${slack.webhook.url}") String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    @Override
    public void send(NotificationMessage message) {
        if (webhookUrl.isBlank()) {
            log.warn("[SLACK] No webhook URL configured — skipping");
            return;
        }
        try {
            Map<String, String> body = Map.of("text",
                    "*" + message.getSubject() + "*\n" + message.getBody());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(webhookUrl, entity, String.class);
            log.info("[SLACK] Sent | {}", message.getSubject());
        } catch (Exception e) {
            log.error("[SLACK] Failed: {}", e.getMessage());
        }
    }

    @Override
    public String getChannelName() {
        return "SLACK";
    }
}
