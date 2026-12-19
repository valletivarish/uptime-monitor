package com.varish.uptime.statuspage;

import com.varish.uptime.auth.Team;
import com.varish.uptime.auth.TeamRepository;
import com.varish.uptime.check.CheckResultRepository;
import com.varish.uptime.check.IncidentRepository;
import com.varish.uptime.common.NotFoundException;
import com.varish.uptime.monitor.Monitor;
import com.varish.uptime.monitor.MonitorRepository;
import com.varish.uptime.statuspage.StatusPage.MonitorSummary;
import com.varish.uptime.statuspage.StatusPage.OpenIncident;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatusPageService {

    private final TeamRepository teams;
    private final MonitorRepository monitors;
    private final CheckResultRepository checkResults;
    private final IncidentRepository incidents;

    public StatusPageService(TeamRepository teams, MonitorRepository monitors, CheckResultRepository checkResults,
                             IncidentRepository incidents) {
        this.teams = teams;
        this.monitors = monitors;
        this.checkResults = checkResults;
        this.incidents = incidents;
    }

    // Public and unauthenticated, so it's cached for 30s (see AppConfig) to keep heavy traffic off the database.
    @Cacheable(cacheNames = StatusPage.CACHE, key = "#slug")
    public StatusPage get(String slug) {
        Team team = teams.findBySlug(slug).orElseThrow(() -> new NotFoundException("Status page not found"));
        List<Monitor> visible = monitors.findAllByTeamIdAndPausedFalseOrderByName(team.getId());
        Instant dayAgo = Instant.now().minus(Duration.ofHours(24));

        List<MonitorSummary> summaries = visible.stream()
                .map(m -> new MonitorSummary(m.getName(), m.getStatus(), checkResults.uptimePercent(m.getId(), dayAgo)))
                .toList();

        Map<Long, Monitor> byId = visible.stream().collect(Collectors.toMap(Monitor::getId, Function.identity()));
        List<OpenIncident> open = incidents.findByMonitorIdInAndResolvedAtIsNull(byId.keySet()).stream()
                .map(i -> new OpenIncident(byId.get(i.getMonitorId()).getName(), i.getStartedAt(), i.getCause()))
                .sorted(Comparator.comparing(OpenIncident::startedAt).reversed())
                .toList();

        return new StatusPage(team.getName(), summaries, open);
    }
}
