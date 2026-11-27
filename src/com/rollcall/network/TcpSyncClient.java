package com.rollcall.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * TCP Socket client for querying the RollCall TCP Sync Server.
 */
public final class TcpSyncClient {
    private TcpSyncClient() {}

    public static String sendCommand(String host, int port, String command) throws IOException {
        try (Socket socket = new Socket(host, port);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            out.println(command);
            return in.readLine();
        }
    }
}
