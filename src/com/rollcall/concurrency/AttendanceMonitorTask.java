package com.rollcall.concurrency;

import com.rollcall.service.AttendanceService;

import java.util.List;
import java.util.Map;

/**
 * Runnable task that monitors attendance thresholds and records alerts.
 */
public class AttendanceMonitorTask implements Runnable {
    private final AttendanceService service;
    private final long intervalMs;
    private volatile boolean running = true;
    private volatile int lastAlertCount = 0;

    public AttendanceMonitorTask(AttendanceService service, long intervalMs) {
        this.service = service;
        this.intervalMs = intervalMs;
    }

    @Override
    public void run() {
        while (running) {
            try {
                List<Map<String, Object>> defaulters = service.getDefaulters(75.0);
                lastAlertCount = defaulters.size();
                Thread.sleep(intervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void shutdown() {
        running = false;
    }

    public int getLastAlertCount() {
        return lastAlertCount;
    }
}
