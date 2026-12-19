package com.varish.uptime.check;

import com.varish.uptime.monitor.Monitor;
import com.varish.uptime.monitor.MonitorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;

@Component
public class CheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(CheckScheduler.class);

    // Longer than the slowest possible check (20s max timeout) and shorter than the
    // smallest interval (30s), so the lock never blocks the monitor's next real check.
    private static final Duration LOCK_TTL = Duration.ofSeconds(25);
    private static final Duration RETENTION = Duration.ofDays(30);

    private final MonitorRepository monitors;
    private final CheckResultRepository checkResults;
    private final CheckService checkService;
    private final ExecutorService checkExecutor;
    private final StringRedisTemplate redis;

    public CheckScheduler(MonitorRepository monitors, CheckResultRepository checkResults, CheckService checkService,
                          ExecutorService checkExecutor, StringRedisTemplate redis) {
        this.monitors = monitors;
        this.checkResults = checkResults;
        this.checkService = checkService;
        this.checkExecutor = checkExecutor;
        this.redis = redis;
    }

    @Scheduled(fixedDelay = 5000)
    public void runDueChecks() {
        for (Monitor monitor : monitors.findDue(Instant.now())) {
            if (tryLock(monitor.getId())) {
                checkExecutor.execute(() -> {
                    try {
                        checkService.runCheck(monitor.getId());
                    } catch (Exception e) {
                        log.error("Check failed for monitor {}", monitor.getId(), e);
                    }
                });
            }
        }
    }

    /**
     * SET key value NX PX ttl: only one app instance gets the lock for a given monitor. The lock
     * is left to expire rather than deleted, so another instance that read the monitor as due
     * just before this check moved nextCheckAt forward can't run it again straight away.
     */
    private boolean tryLock(Long monitorId) {
        Boolean acquired = redis.opsForValue().setIfAbsent("check-lock:" + monitorId, "1", LOCK_TTL);
        return Boolean.TRUE.equals(acquired);
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void deleteOldResults() {
        int deleted = checkResults.deleteOlderThan(Instant.now().minus(RETENTION));
        log.info("Deleted {} check results older than {} days", deleted, RETENTION.toDays());
    }
}
