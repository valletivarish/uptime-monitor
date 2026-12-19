package com.varish.uptime.monitor;

import com.varish.uptime.check.CheckResult;
import com.varish.uptime.check.CheckResultRepository;
import com.varish.uptime.check.Incident;
import com.varish.uptime.check.IncidentRepository;
import com.varish.uptime.common.NotFoundException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Every lookup takes the teamId from the caller's JWT, so a team can only ever see its own monitors.
 * Another team's monitor id gives the same 404 as one that doesn't exist.
 */
@Service
public class MonitorService {

    private static final int DEFAULT_TIMEOUT_MS = 10_000;
    private static final int DEFAULT_EXPECTED_STATUS = 200;

    private final MonitorRepository monitors;
    private final CheckResultRepository checkResults;
    private final IncidentRepository incidents;

    public MonitorService(MonitorRepository monitors, CheckResultRepository checkResults,
                          IncidentRepository incidents) {
        this.monitors = monitors;
        this.checkResults = checkResults;
        this.incidents = incidents;
    }

    public List<Monitor> list(Long teamId) {
        return monitors.findAllByTeamIdOrderById(teamId);
    }

    public Monitor get(Long teamId, Long id) {
        return monitors.findByIdAndTeamId(id, teamId)
                .orElseThrow(() -> new NotFoundException("Monitor " + id + " not found"));
    }

    @Transactional
    public Monitor create(Long teamId, MonitorRequest request) {
        Monitor monitor = new Monitor(teamId);
        apply(monitor, request);
        return monitors.save(monitor);
    }

    @Transactional
    public Monitor update(Long teamId, Long id, MonitorRequest request) {
        Monitor monitor = get(teamId, id);
        apply(monitor, request);
        return monitors.save(monitor);
    }

    @Transactional
    public void delete(Long teamId, Long id) {
        // check_results and incidents are removed by ON DELETE CASCADE in the schema
        monitors.delete(get(teamId, id));
    }

    public MonitorStats stats(Long teamId, Long id) {
        get(teamId, id);
        Instant now = Instant.now();
        Instant dayAgo = now.minus(Duration.ofHours(24));
        return new MonitorStats(
                checkResults.uptimePercent(id, dayAgo),
                checkResults.uptimePercent(id, now.minus(Duration.ofDays(7))),
                checkResults.averageResponseMs(id, dayAgo));
    }

    public List<CheckResult> recentChecks(Long teamId, Long id, int limit) {
        get(teamId, id);
        int capped = Math.clamp(limit, 1, 1000);
        return checkResults.findByMonitorIdOrderByCheckedAtDesc(id, Limit.of(capped));
    }

    public List<Incident> incidents(Long teamId, Long id) {
        get(teamId, id);
        return incidents.findByMonitorIdOrderByStartedAtDesc(id);
    }

    private void apply(Monitor monitor, MonitorRequest request) {
        monitor.setName(request.name().trim());
        monitor.setUrl(request.url().trim());
        monitor.setMethod(request.method());
        monitor.setIntervalSeconds(request.intervalSeconds());
        monitor.setTimeoutMs(request.timeoutMs() != null ? request.timeoutMs() : DEFAULT_TIMEOUT_MS);
        monitor.setExpectedStatus(request.expectedStatus() != null ? request.expectedStatus() : DEFAULT_EXPECTED_STATUS);
        monitor.setAlertWebhookUrl(blankToNull(request.alertWebhookUrl()));
        monitor.setAlertEmail(blankToNull(request.alertEmail()));
        monitor.setPaused(request.paused());
        // Check new or changed monitors on the next scheduler tick rather than waiting a full interval.
        monitor.setNextCheckAt(Instant.now());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
