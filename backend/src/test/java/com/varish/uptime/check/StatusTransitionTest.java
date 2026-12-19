package com.varish.uptime.check;

import com.varish.uptime.check.StatusTransition.Change;
import com.varish.uptime.check.StatusTransition.Result;
import com.varish.uptime.monitor.MonitorStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StatusTransitionTest {

    @Test
    void oneFailureDoesNotTakeAnUpMonitorDown() {
        Result result = StatusTransition.next(MonitorStatus.UP, 0, false);

        assertThat(result).isEqualTo(new Result(MonitorStatus.UP, 1, Change.NONE));
    }

    @Test
    void secondFailureInARowGoesDownAndOpensIncident() {
        Result result = StatusTransition.next(MonitorStatus.UP, 1, false);

        assertThat(result).isEqualTo(new Result(MonitorStatus.DOWN, 2, Change.WENT_DOWN));
    }

    @Test
    void furtherFailuresWhileDownDoNotOpenAnotherIncident() {
        Result result = StatusTransition.next(MonitorStatus.DOWN, 2, false);

        assertThat(result).isEqualTo(new Result(MonitorStatus.DOWN, 3, Change.NONE));
    }

    @Test
    void oneSuccessBringsADownMonitorBackUp() {
        Result result = StatusTransition.next(MonitorStatus.DOWN, 5, true);

        assertThat(result).isEqualTo(new Result(MonitorStatus.UP, 0, Change.CAME_UP));
    }

    @Test
    void successAfterASingleFailureResetsTheCounterWithoutAnAlert() {
        Result result = StatusTransition.next(MonitorStatus.UP, 1, true);

        assertThat(result).isEqualTo(new Result(MonitorStatus.UP, 0, Change.NONE));
    }

    @Test
    void newMonitorGoesUpOnFirstSuccessWithoutAnAlert() {
        Result result = StatusTransition.next(MonitorStatus.PENDING, 0, true);

        assertThat(result).isEqualTo(new Result(MonitorStatus.UP, 0, Change.NONE));
    }

    @Test
    void newMonitorThatNeverRespondsGoesDownAfterTwoFailures() {
        Result first = StatusTransition.next(MonitorStatus.PENDING, 0, false);
        Result second = StatusTransition.next(first.status(), first.consecutiveFailures(), false);

        assertThat(first.status()).isEqualTo(MonitorStatus.PENDING);
        assertThat(second).isEqualTo(new Result(MonitorStatus.DOWN, 2, Change.WENT_DOWN));
    }
}
