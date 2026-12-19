package com.varish.uptime.check;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface CheckResultRepository extends JpaRepository<CheckResult, Long> {

    List<CheckResult> findByMonitorIdOrderByCheckedAtDesc(Long monitorId, Limit limit);

    long countByMonitorIdAndCheckedAtAfter(Long monitorId, Instant since);

    long countByMonitorIdAndOkTrueAndCheckedAtAfter(Long monitorId, Instant since);

    @Query("select avg(c.responseMs) from CheckResult c where c.monitorId = :monitorId and c.checkedAt > :since")
    Double averageResponseMs(@Param("monitorId") Long monitorId, @Param("since") Instant since);

    /**
     * Percentage of successful checks since the given time, or null if there were none.
     */
    default Double uptimePercent(Long monitorId, Instant since) {
        long total = countByMonitorIdAndCheckedAtAfter(monitorId, since);
        if (total == 0) {
            return null;
        }
        return 100.0 * countByMonitorIdAndOkTrueAndCheckedAtAfter(monitorId, since) / total;
    }

    @Transactional
    @Modifying
    @Query("delete from CheckResult c where c.checkedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
