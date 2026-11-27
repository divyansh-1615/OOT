package com.rollcall.concurrency;

import com.rollcall.service.AttendanceService;
import com.rollcall.storage.DataStorageManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates background daemon and worker threads and provides runtime telemetry.
 */
public class BackgroundTaskManager {
    private final AutoBackupThread backupThread;
    private final AttendanceMonitorTask monitorTask;
    private final Thread monitorThread;

    public BackgroundTaskManager(AttendanceService service, DataStorageManager storage) {
        this.backupThread = new AutoBackupThread(service, storage, 60_000L);
        this.monitorTask = new AttendanceMonitorTask(service, 30_000L);
        this.monitorThread = new Thread(monitorTask, "RollCall-ThresholdMonitor");
        this.monitorThread.setDaemon(true);
        this.monitorThread.setPriority(Thread.NORM_PRIORITY);
    }

    public void startAll() {
        backupThread.start();
        monitorThread.start();
    }

    public void stopAll() {
        backupThread.shutdown();
        monitorTask.shutdown();
        monitorThread.interrupt();
    }

    public List<Map<String, Object>> getThreadTelemetry() {
        List<Map<String, Object>> threads = new ArrayList<>();
        Thread[] watched = { Thread.currentThread(), backupThread, monitorThread };
        for (Thread t : watched) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", t.getName());
            m.put("state", t.getState().name());
            m.put("priority", t.getPriority());
            m.put("daemon", t.isDaemon());
            m.put("alive", t.isAlive());
            threads.add(m);
        }
        return threads;
    }

    public int getBackupCount() {
        return backupThread.getBackupCount();
    }

    public int getLastAlertCount() {
        return monitorTask.getLastAlertCount();
    }
}
