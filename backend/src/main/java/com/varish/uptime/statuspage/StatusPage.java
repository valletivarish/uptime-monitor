package com.varish.uptime.statuspage;

import com.varish.uptime.monitor.MonitorStatus;

import java.time.Instant;
import java.util.List;

public record StatusPage(String teamName, List<MonitorSummary> monitors, List<OpenIncident> openIncidents) {

    public static final String CACHE = "status-page";

    public record MonitorSummary(String name, MonitorStatus status, Double uptime24h) {
    }

    public record OpenIncident(String monitorName, Instant startedAt, String cause) {
    }
}
