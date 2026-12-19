package com.varish.uptime.monitor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {

    List<Monitor> findAllByTeamIdOrderById(Long teamId);

    Optional<Monitor> findByIdAndTeamId(Long id, Long teamId);

    List<Monitor> findAllByTeamIdAndPausedFalseOrderByName(Long teamId);

    @Query("select m from Monitor m where m.paused = false and m.nextCheckAt <= :now")
    List<Monitor> findDue(@Param("now") Instant now);

    // Updates only the state columns, so an edit the user saves while a check is running
    // (rename, pause, new URL) isn't overwritten with the stale copy the check started with.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Monitor m set m.status = :status, m.consecutiveFailures = :failures,
                m.lastCheckedAt = :checkedAt, m.nextCheckAt = :nextCheckAt, m.lastResponseMs = :responseMs
            where m.id = :id""")
    void updateState(@Param("id") Long id, @Param("status") MonitorStatus status, @Param("failures") int failures,
                     @Param("checkedAt") Instant checkedAt, @Param("nextCheckAt") Instant nextCheckAt,
                     @Param("responseMs") Integer responseMs);
}
