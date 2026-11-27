# RollCall — Smart Attendance Management System

Object Oriented Techniques using Java (OOT) Capstone Project.

## Architecture & Java Concepts Covered

- **Unit 1 (Java Basics):** Modular classes, constructors, control flow, command-line arguments (`--port`, `--cli`, `--gui`), and `ConsoleRunner` interactive CLI.
- **Unit 2 (OOP, Arrays & Lambdas):** Abstract `Person` hierarchy (`Student`, `Faculty`, `Admin`), interfaces (`Identifiable`, `Authenticatable`, `Reportable`, `Persistable`), method overloading (`markAttendance` overloads), method overriding, jagged 2D arrays (`buildCourseSessionJaggedMatrix`), and lambda expressions (`AttendanceFilter`).
- **Unit 3 (Packages, Exceptions & Strings):** Logical package architecture (`model`, `service`, `reporting`, `storage`, `concurrency`, `network`, `ui`, `util`), custom checked exceptions (`AttendanceException`, `DuplicateRecordException`, `InvalidRollNumberException`, `UnauthorizedAccessException`), `try-catch-finally`, nested `try`, and `String` / `StringBuilder` / `StringBuffer` processing.
- **Unit 4 (Concurrency, I/O Streams & Sockets):** `AutoBackupThread` (daemon `Thread` subclass, `MIN_PRIORITY`), `AttendanceMonitorTask` (`Runnable`, `NORM_PRIORITY`), `synchronized` repository/service methods, Character Streams (`BufferedReader`/`BufferedWriter` for CSV) & Byte Streams (`ObjectInputStream`/`ObjectOutputStream` for binary snapshot backup/recovery), plus `TcpSyncServer` / `TcpSyncClient` TCP socket communication.
- **Unit 5 (GUI, Generics & Collections):** Multi-page web application served by the Java HTTP server, `SwingAppFrame` desktop Swing/AWT interface (`--gui`), generic `Repository<T, ID>` / `InMemoryRepository` / `CollectionUtils`, and `ArrayList`, `LinkedList`, `HashMap`, `HashSet`, and `TreeSet`.

## Running Locally

```bash
mkdir -p out
find src -name "*.java" > sources.txt
javac -d out @sources.txt
java -cp out com.rollcall.Main --port=8080
```

Optional modes:
- `--cli` — Launch interactive console mode
- `--gui` — Launch Swing/AWT desktop window alongside the web server
