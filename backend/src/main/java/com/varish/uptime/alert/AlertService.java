package com.varish.uptime.alert;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.varish.uptime.monitor.Monitor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Sends a state change to the monitor's webhook and/or email address. Any failure is logged and
 * swallowed: a broken Slack URL must never stop the monitor from being checked.
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final HttpClient httpClient;
    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final String mailFrom;

    public AlertService(HttpClient httpClient, JavaMailSender mailSender, ObjectMapper objectMapper,
                        @Value("${app.mail.from}") String mailFrom) {
        this.httpClient = httpClient;
        this.mailSender = mailSender;
        this.objectMapper = objectMapper;
        this.mailFrom = mailFrom;
    }

    public void send(Monitor monitor, String text) {
        if (monitor.getAlertWebhookUrl() != null) {
            sendWebhook(monitor.getAlertWebhookUrl(), text);
        }
        if (monitor.getAlertEmail() != null) {
            sendEmail(monitor.getAlertEmail(), text);
        }
    }

    // {"text": "..."} is the payload format of Slack incoming webhooks; Mattermost and others accept it too.
    private void sendWebhook(String url, String text) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(Map.of("text", text))))
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 300) {
                log.warn("Webhook alert to {} returned HTTP {}", url, response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("Webhook alert to {} failed: {}", url, e.toString());
        }
    }

    private void sendEmail(String to, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(to);
            message.setSubject("[uptime] " + text);
            message.setText(text);
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Email alert to {} failed: {}", to, e.toString());
        }
    }
}
