package com.varish.uptime.monitor;

import java.time.Instant;

public record MonitorResponse(
        Long id,
        String name,
        String url,
        CheckMethod method,
        int intervalSeconds,
        int timeoutMs,
        int expectedStatus,
        String alertWebhookUrl,
        String alertEmail,
        boolean paused,
        MonitorStatus status,
        Instant lastCheckedAt,
        Instant nextCheckAt,
        int consecutiveFailures,
        Integer lastResponseMs) {

    public static MonitorResponse from(Monitor m) {
        return new MonitorResponse(m.getId(), m.getName(), m.getUrl(), m.getMethod(), m.getIntervalSeconds(),
                m.getTimeoutMs(), m.getExpectedStatus(), m.getAlertWebhookUrl(), m.getAlertEmail(), m.isPaused(),
                m.getStatus(), m.getLastCheckedAt(), m.getNextCheckAt(), m.getConsecutiveFailures(),
                m.getLastResponseMs());
    }
}
