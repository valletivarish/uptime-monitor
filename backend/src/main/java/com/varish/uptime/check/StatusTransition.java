package com.varish.uptime.check;

import com.varish.uptime.monitor.MonitorStatus;

/**
 * Works out a monitor's next state from its current state and the latest check. No I/O, so it's
 * easy to unit test.
 *
 * A single failed check is often a network blip, so a monitor only goes DOWN after
 * {@value #FAILURES_BEFORE_DOWN} failures in a row. One successful check brings it back UP.
 */
public final class StatusTransition {

    public static final int FAILURES_BEFORE_DOWN = 2;

    public enum Change { NONE, WENT_DOWN, CAME_UP }

    public record Result(MonitorStatus status, int consecutiveFailures, Change change) {
    }

    private StatusTransition() {
    }

    public static Result next(MonitorStatus current, int consecutiveFailures, boolean checkOk) {
        if (checkOk) {
            Change change = current == MonitorStatus.DOWN ? Change.CAME_UP : Change.NONE;
            return new Result(MonitorStatus.UP, 0, change);
        }
        int failures = consecutiveFailures + 1;
        if (failures >= FAILURES_BEFORE_DOWN && current != MonitorStatus.DOWN) {
            return new Result(MonitorStatus.DOWN, failures, Change.WENT_DOWN);
        }
        return new Result(current, failures, Change.NONE);
    }
}
