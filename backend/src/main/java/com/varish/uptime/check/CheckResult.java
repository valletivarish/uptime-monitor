package com.varish.uptime.check;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "check_results")
public class CheckResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long monitorId;
    private Instant checkedAt;
    private boolean ok;
    private Integer statusCode;
    private Integer responseMs;
    private String error;

    protected CheckResult() {
    }

    public CheckResult(Long monitorId, Instant checkedAt, boolean ok, Integer statusCode, Integer responseMs,
                       String error) {
        this.monitorId = monitorId;
        this.checkedAt = checkedAt;
        this.ok = ok;
        this.statusCode = statusCode;
        this.responseMs = responseMs;
        this.error = error;
    }

    public Long getId() {
        return id;
    }

    public Long getMonitorId() {
        return monitorId;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public boolean isOk() {
        return ok;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public Integer getResponseMs() {
        return responseMs;
    }

    public String getError() {
        return error;
    }
}
