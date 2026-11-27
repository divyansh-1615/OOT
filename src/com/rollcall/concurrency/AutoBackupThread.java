package com.rollcall.concurrency;

import com.rollcall.reporting.ReportGenerator;
import com.rollcall.service.AttendanceService;
import com.rollcall.storage.DataStorageManager;

/**
 * Daemon Thread subclass that periodically persists binary snapshots and CSV exports.
 */
public class AutoBackupThread extends Thread {
    private final AttendanceService service;
    private final DataStorageManager storage;
    private final long intervalMs;
    private volatile boolean running = true;
    private volatile int backupCount = 0;

    public AutoBackupThread(AttendanceService service, DataStorageManager storage, long intervalMs) {
        super("RollCall-AutoBackup");
        this.service = service;
        this.storage = storage;
        this.intervalMs = intervalMs;
        setDaemon(true);
        setPriority(Thread.MIN_PRIORITY);
    }

    @Override
    public void run() {
        ReportGenerator generator = new ReportGenerator(service);
        while (running) {
            try {
                Thread.sleep(intervalMs);
                storage.saveBinaryBackup(service);
                storage.writeCharacterCsv(generator.generateCsvReport());
                backupCount++;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ignored) {
            }
        }
    }

    public void shutdown() {
        running = false;
        interrupt();
    }

    public int getBackupCount() {
        return backupCount;
    }
}
