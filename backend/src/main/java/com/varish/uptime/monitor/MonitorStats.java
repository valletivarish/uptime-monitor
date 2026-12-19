package com.varish.uptime.monitor;

/**
 * Uptime values are percentages, null when there were no checks in the window.
 */
public record MonitorStats(Double uptime24h, Double uptime7d, Double avgResponseMs24h) {
}
