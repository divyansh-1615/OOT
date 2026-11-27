package com.rollcall.storage;

import com.rollcall.model.AttendanceRecord;
import com.rollcall.model.Course;
import com.rollcall.model.Student;
import com.rollcall.service.AttendanceService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Handles Character Stream (CSV/text) and Byte Stream (Object Serialization) persistence,
 * backup, and recovery.
 */
public class DataStorageManager {
    private final File dataDir;
    private final File snapshotFile;
    private final File csvExportFile;

    public DataStorageManager(String baseDir) {
        this.dataDir = new File(baseDir);
        if (!this.dataDir.exists()) {
            this.dataDir.mkdirs();
        }
        this.snapshotFile = new File(this.dataDir, "rollcall_backup.ser");
        this.csvExportFile = new File(this.dataDir, "rollcall_records.csv");
    }

    public static final class SystemSnapshot implements Serializable {
        private static final long serialVersionUID = 1L;
        public final List<Student> students;
        public final List<Course> courses;
        public final List<AttendanceRecord> records;
        public final String savedAt;

        public SystemSnapshot(List<Student> students, List<Course> courses, List<AttendanceRecord> records) {
            this.students = students;
            this.courses = courses;
            this.records = records;
            this.savedAt = LocalDateTime.now().toString();
        }
    }

    /**
     * Byte Stream backup using ObjectOutputStream.
     */
    public synchronized String saveBinaryBackup(AttendanceService service) throws IOException {
        SystemSnapshot snapshot = new SystemSnapshot(
                service.getStudentRepo().findAll(),
                service.getCourseRepo().findAll(),
                service.getRecordRepo().findAll()
        );
        ObjectOutputStream oos = null;
        try {
            oos = new ObjectOutputStream(new FileOutputStream(snapshotFile));
            oos.writeObject(snapshot);
            oos.flush();
            return snapshotFile.getAbsolutePath();
        } finally {
            if (oos != null) {
                try { oos.close(); } catch (IOException ignored) {}
            }
        }
    }

    /**
     * Byte Stream recovery using ObjectInputStream.
     */
    public synchronized boolean restoreBinaryBackup(AttendanceService service) throws IOException, ClassNotFoundException {
        if (!snapshotFile.exists()) {
            return false;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(snapshotFile))) {
            Object obj = ois.readObject();
            if (obj instanceof SystemSnapshot snap) {
                service.getStudentRepo().clearAndLoad(snap.students);
                service.getCourseRepo().clearAndLoad(snap.courses);
                service.getRecordRepo().clearAndLoad(snap.records);
                service.rebuildIndexes();
                service.logActivity("System", "RESTORE_BACKUP",
                        "Restored binary snapshot from " + snap.savedAt, "INFO");
                return true;
            }
        }
        return false;
    }

    /**
     * Character Stream export using BufferedWriter and FileWriter.
     */
    public synchronized File writeCharacterCsv(String csvContent) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(csvExportFile, StandardCharsets.UTF_8))) {
            writer.write(csvContent);
            writer.flush();
        }
        return csvExportFile;
    }

    /**
     * Character Stream reader using BufferedReader and FileReader.
     */
    public synchronized int countCsvLines() throws IOException {
        if (!csvExportFile.exists()) return 0;
        int lines = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(csvExportFile, StandardCharsets.UTF_8))) {
            while (reader.readLine() != null) {
                lines++;
            }
        }
        return lines;
    }

    public boolean hasBackup() {
        return snapshotFile.exists();
    }

    public long getBackupSizeBytes() {
        return snapshotFile.exists() ? snapshotFile.length() : 0L;
    }

    public long getBackupLastModified() {
        return snapshotFile.exists() ? snapshotFile.lastModified() : 0L;
    }
}
