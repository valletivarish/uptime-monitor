package com.varish.uptime.monitor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body for create and update. Optional numbers fall back to defaults in MonitorService.
 */
public record MonitorRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 2048) @Pattern(regexp = "https?://\\S+", message = "must be an http(s) URL") String url,
        @NotNull CheckMethod method,
        @NotNull @Min(30) @Max(86400) Integer intervalSeconds,
        @Min(1000) @Max(20000) Integer timeoutMs,
        @Min(100) @Max(599) Integer expectedStatus,
        @Size(max = 2048) @Pattern(regexp = "https?://\\S+", message = "must be an http(s) URL") String alertWebhookUrl,
        @Size(max = 255) @Email String alertEmail,
        boolean paused) {
}
