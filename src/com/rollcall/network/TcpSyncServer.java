package com.rollcall.network;

import com.rollcall.reporting.ReportGenerator;
import com.rollcall.service.AttendanceService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;

/**
 * TCP Socket server for client-server telemetry and attendance queries.
 */
public class TcpSyncServer implements Runnable {
    private final int port;
    private final AttendanceService service;
    private volatile boolean running = true;
    private ServerSocket serverSocket;

    public TcpSyncServer(int port, AttendanceService service) {
        this.port = port;
        this.service = service;
    }

    public void startAsync() {
        Thread t = new Thread(this, "RollCall-TcpSyncServer");
        t.setDaemon(true);
        t.setPriority(Thread.MAX_PRIORITY);
        t.start();
    }

    @Override
    public void run() {
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            while (running) {
                Socket client = ss.accept();
                Thread worker = new Thread(() -> handleClient(client), "TcpSync-Worker");
                worker.setDaemon(true);
                worker.start();
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("TCP Sync Server error on port " + port + ": " + e.getMessage());
            }
        }
    }

    private void handleClient(Socket client) {
        try (Socket s = client;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
            String line = in.readLine();
            if (line == null) return;
            String cmd = line.trim().toUpperCase();
            switch (cmd) {
                case "PING" -> out.println("PONG");
                case "STATS" -> {
                    Map<String, Object> m = service.getDashboardMetrics();
                    out.println("STUDENTS=" + m.get("totalStudents")
                            + ";COURSES=" + m.get("totalCourses")
                            + ";RECORDS=" + m.get("totalRecords")
                            + ";RATE=" + m.get("overallAttendanceRate") + "%");
                }
                case "SUMMARY" -> out.println(new ReportGenerator(service).formatSummary().replace("\n", " | "));
                default -> out.println("UNKNOWN_COMMAND");
            }
        } catch (IOException ignored) {
        }
    }

    public int getPort() {
        return port;
    }

    public boolean isRunning() {
        return running && serverSocket != null && !serverSocket.isClosed();
    }

    public void stop() {
        running = false;
        if (serverSocket != null) {
            try { serverSocket.close(); } catch (IOException ignored) {}
        }
    }
}
