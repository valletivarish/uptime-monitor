package com.varish.uptime.monitor;

import com.varish.uptime.auth.AuthUser;
import com.varish.uptime.check.CheckResult;
import com.varish.uptime.check.Incident;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/monitors")
public class MonitorController {

    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping
    public List<MonitorResponse> list(@AuthenticationPrincipal AuthUser user) {
        return monitorService.list(user.teamId()).stream().map(MonitorResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitorResponse create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody MonitorRequest request) {
        return MonitorResponse.from(monitorService.create(user.teamId(), request));
    }

    @GetMapping("/{id}")
    public MonitorResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return MonitorResponse.from(monitorService.get(user.teamId(), id));
    }

    @PutMapping("/{id}")
    public MonitorResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                  @Valid @RequestBody MonitorRequest request) {
        return MonitorResponse.from(monitorService.update(user.teamId(), id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        monitorService.delete(user.teamId(), id);
    }

    @GetMapping("/{id}/stats")
    public MonitorStats stats(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return monitorService.stats(user.teamId(), id);
    }

    @GetMapping("/{id}/checks")
    public List<CheckResult> checks(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                    @RequestParam(defaultValue = "100") int limit) {
        return monitorService.recentChecks(user.teamId(), id, limit);
    }

    @GetMapping("/{id}/incidents")
    public List<Incident> incidents(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return monitorService.incidents(user.teamId(), id);
    }
}
