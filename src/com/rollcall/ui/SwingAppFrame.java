package com.rollcall.ui;

import com.rollcall.model.AttendanceStatus;
import com.rollcall.model.Course;
import com.rollcall.model.Student;
import com.rollcall.reporting.ReportGenerator;
import com.rollcall.service.AttendanceService;
import com.rollcall.service.AuthService;
import com.rollcall.util.AttendanceException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;

/**
 * Swing & AWT Desktop GUI (Unit 5 requirement) featuring Login, Dashboard,
 * Data Entry, Search, and Reports views.
 */
public class SwingAppFrame extends JFrame {
    private final AttendanceService service;
    private final AuthService authService;
    private final CardLayout rootLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootLayout);
    private final DefaultTableModel studentTableModel = new DefaultTableModel(
            new String[]{"Roll No", "Name", "Department", "Semester", "Attendance %"}, 0);
    private final JTextArea reportArea = new JTextArea();

    public SwingAppFrame(AttendanceService service, AuthService authService) {
        super("RollCall - Attendance Management");
        this.service = service;
        this.authService = authService;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(960, 640);
        setLocationRelativeTo(null);

        rootPanel.add(buildLoginPanel(), "LOGIN");
        rootPanel.add(buildMainTabs(), "APP");
        add(rootPanel);
        refreshStudents("");
        refreshReport();
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(248, 250, 252));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("RollCall Sign In");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(15, 23, 42));

        JTextField userField = new JTextField("faculty", 18);
        JPasswordField passField = new JPasswordField("faculty123", 18);
        JButton loginBtn = new JButton("Sign In");
        loginBtn.setBackground(new Color(29, 78, 216));
        loginBtn.setForeground(Color.WHITE);

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; panel.add(title, gbc);
        gbc.gridwidth = 1;
        gbc.gridy = 1; gbc.gridx = 0; panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1; panel.add(userField, gbc);
        gbc.gridy = 2; gbc.gridx = 0; panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1; panel.add(passField, gbc);
        gbc.gridy = 3; gbc.gridx = 0; gbc.gridwidth = 2; panel.add(loginBtn, gbc);

        loginBtn.addActionListener(e -> {
            try {
                authService.login(userField.getText(), new String(passField.getPassword()));
                rootLayout.show(rootPanel, "APP");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        return panel;
    }

    private JTabbedPane buildMainTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard & Search", buildSearchPanel());
        tabs.addTab("Mark Attendance", buildEntryPanel());
        tabs.addTab("Reports", buildReportPanel());
        return tabs;
    }

    private JPanel buildSearchPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField searchField = new JTextField(24);
        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> refreshStudents(searchField.getText()));
        top.add(new JLabel("Filter Student:"));
        top.add(searchField);
        top.add(searchBtn);

        JTable table = new JTable(studentTableModel);
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildEntryPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField rollField = new JTextField(16);
        JComboBox<String> courseBox = new JComboBox<>();
        for (Course c : service.getAllCourses()) {
            courseBox.addItem(c.getCode());
        }
        JComboBox<AttendanceStatus> statusBox = new JComboBox<>(AttendanceStatus.values());
        JButton saveBtn = new JButton("Record Attendance");

        gbc.gridx = 0; gbc.gridy = 0; panel.add(new JLabel("Roll No:"), gbc);
        gbc.gridx = 1; panel.add(rollField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; panel.add(new JLabel("Course:"), gbc);
        gbc.gridx = 1; panel.add(courseBox, gbc);
        gbc.gridx = 0; gbc.gridy = 2; panel.add(new JLabel("Status:"), gbc);
        gbc.gridx = 1; panel.add(statusBox, gbc);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; panel.add(saveBtn, gbc);

        saveBtn.addActionListener(e -> {
            try {
                service.markAttendance(
                        rollField.getText(),
                        (String) courseBox.getSelectedItem(),
                        LocalDate.now(),
                        (AttendanceStatus) statusBox.getSelectedItem(),
                        "Swing-Faculty",
                        ""
                );
                refreshStudents("");
                refreshReport();
                JOptionPane.showMessageDialog(this, "Attendance recorded.");
            } catch (AttendanceException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        return panel;
    }

    private JPanel buildReportPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        reportArea.setEditable(false);
        reportArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JButton refreshBtn = new JButton("Refresh Summary");
        refreshBtn.addActionListener(e -> refreshReport());
        panel.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        panel.add(refreshBtn, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshStudents(String query) {
        studentTableModel.setRowCount(0);
        List<Student> list = service.searchStudents(query);
        for (Student s : list) {
            var sum = service.getStudentAttendanceSummary(s.getRollNo());
            studentTableModel.addRow(new Object[]{
                    s.getRollNo(), s.getName(), s.getDepartment(), s.getSemester(), sum.get("percentage") + "%"
            });
        }
    }

    private void refreshReport() {
        reportArea.setText(new ReportGenerator(service).formatSummary());
    }

    public static void launch(AttendanceService service, AuthService authService) {
        SwingUtilities.invokeLater(() -> new SwingAppFrame(service, authService).setVisible(true));
    }
}
