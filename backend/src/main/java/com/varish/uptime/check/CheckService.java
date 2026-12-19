package com.varish.uptime.check;

import com.varish.uptime.alert.AlertService;
import com.varish.uptime.monitor.Monitor;
import com.varish.uptime.monitor.MonitorRepository;
import com.varish.uptime.monitor.MonitorResponse;
import com.varish.uptime.stream.SseBroadcaster;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Runs one check for one monitor: sends the request, stores the result, updates the monitor's
 * state, opens or resolves an incident, alerts on a change and pushes the new state to the dashboard.
 */
@Service
public class CheckService {

    private final HttpClient httpClient;
    private final MonitorRepository monitors;
    private final CheckResultRepository checkResults;
    private final IncidentRepository incidents;
    private final AlertService alertService;
    private final SseBroadcaster broadcaster;
    private final TransactionTemplate transactionTemplate;
    private final MeterRegistry meterRegistry;
    private final Timer checkTimer;

    public CheckService(HttpClient httpClient, MonitorRepository monitors, CheckResultRepository checkResults,
                        IncidentRepository incidents, AlertService alertService, SseBroadcaster broadcaster,
                        TransactionTemplate transactionTemplate, MeterRegistry meterRegistry) {
        this.httpClient = httpClient;
        this.monitors = monitors;
        this.checkResults = checkResults;
        this.incidents = incidents;
        this.alertService = alertService;
        this.broadcaster = broadcaster;
        this.transactionTemplate = transactionTemplate;
        this.meterRegistry = meterRegistry;
        this.checkTimer = Timer.builder("uptime.check.duration")
                .description("Time taken by the HTTP request of a check")
                .register(meterRegistry);
    }

    public void runCheck(Long monitorId) {
        // Read fresh from the database; the monitor may have been edited or deleted since it was scheduled.
        Monitor monitor = monitors.findById(monitorId).orElse(null);
        if (monitor == null) {
            return;
        }

        Outcome outcome = probe(monitor);
        checkTimer.record(outcome.responseMs(), TimeUnit.MILLISECONDS);
        Counter.builder("uptime.checks")
                .tag("result", outcome.ok() ? "up" : "down")
                .register(meterRegistry)
                .increment();

        StatusTransition.Result next = StatusTransition.next(
                monitor.getStatus(), monitor.getConsecutiveFailures(), outcome.ok());
        Instant now = Instant.now();

        transactionTemplate.executeWithoutResult(tx -> {
            checkResults.save(new CheckResult(monitor.getId(), now, outcome.ok(), outcome.statusCode(),
                    outcome.responseMs(), outcome.error()));
            monitors.updateState(monitor.getId(), next.status(), next.consecutiveFailures(), now,
                    now.plusSeconds(monitor.getIntervalSeconds()), outcome.responseMs());
            switch (next.change()) {
                case WENT_DOWN -> incidents.save(new Incident(monitor.getId(), now, outcome.error()));
                case CAME_UP -> incidents.findFirstByMonitorIdAndResolvedAtIsNull(monitor.getId())
                        .ifPresent(incident -> incident.setResolvedAt(now));
                case NONE -> {
                }
            }
        });

        // Alerts and the live update go out after the commit, so nobody hears about a state that got rolled back.
        switch (next.change()) {
            case WENT_DOWN -> alertService.send(monitor,
                    "%s is DOWN (%s): %s".formatted(monitor.getName(), monitor.getUrl(), outcome.error()));
            case CAME_UP -> alertService.send(monitor,
                    "%s is back UP (%s)".formatted(monitor.getName(), monitor.getUrl()));
            case NONE -> {
            }
        }
        monitors.findById(monitorId).ifPresent(updated ->
                broadcaster.send(updated.getTeamId(), "monitor-updated", MonitorResponse.from(updated)));
    }

    private Outcome probe(Monitor monitor) {
        long start = System.nanoTime();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(monitor.getUrl()))
                    .timeout(Duration.ofMillis(monitor.getTimeoutMs()))
                    .method(monitor.getMethod().name(), HttpRequest.BodyPublishers.noBody())
                    .header("User-Agent", "uptime-monitor")
                    .build();
            // We only care about the status code, so the body is read and thrown away.
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode();
            boolean ok = code == monitor.getExpectedStatus();
            String error = ok ? null : "Expected status " + monitor.getExpectedStatus() + " but got " + code;
            return new Outcome(ok, code, elapsedMs(start), error);
        } catch (HttpTimeoutException e) {
            return new Outcome(false, null, elapsedMs(start), "Timed out after " + monitor.getTimeoutMs() + " ms");
        } catch (ConnectException e) {
            // HttpClient's ConnectException usually has no message (refused, unknown host, unreachable).
            return new Outcome(false, null, elapsedMs(start), "Could not connect to " + monitor.getUrl());
        } catch (IOException | IllegalArgumentException e) {
            return new Outcome(false, null, elapsedMs(start), describe(e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Outcome(false, null, elapsedMs(start), "Check was interrupted");
        }
    }

    private static int elapsedMs(long startNanos) {
        return (int) Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
    }

    private static String describe(Exception e) {
        // e.g. "ConnectException: Connection refused". Some IOExceptions have no message.
        String text = e.getMessage() == null
                ? e.getClass().getSimpleName()
                : e.getClass().getSimpleName() + ": " + e.getMessage();
        return text.length() > 500 ? text.substring(0, 500) : text;
    }

    private record Outcome(boolean ok, Integer statusCode, int responseMs, String error) {
    }
}
