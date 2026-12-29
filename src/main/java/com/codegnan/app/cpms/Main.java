package com.codegnan.app.cpms;

import java.sql.*;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        final String URL = "jdbc:mysql://localhost:3306/Jdbc_project";
        final String DB_USER = "root";// sql database user id
        final String DB_PASSWORD = "9032922508@Pg";// passwrod to get into our database

        try (Connection con = DriverManager.getConnection(URL, DB_USER, DB_PASSWORD)) {
            System.out.println("======================================");
            System.out.println("   CAMPUS PLACEMENT MANAGEMENT SYSTEM");
            System.out.println("======================================");

            boolean running = true;
            while (running) {
                System.out.println("\nMAIN MENU");
                System.out.println("1. Register student");
                System.out.println("2. Admin menu");
                System.out.println("3. Student menu");
                System.out.println("0. Exit");
                System.out.print("Choose: ");
                String choice = sc.nextLine().trim();

                switch (choice) {
                    case "1" -> {
                        System.out.println("\nSTUDENT REGISTRATION");
                        System.out.print("Student name: ");
                        String studentName = sc.nextLine().trim();
                        System.out.print("Department: ");
                        String department = sc.nextLine().trim();

                        if (studentName.isBlank() || department.isBlank()) {
                            System.out.println("Name and department cannot be blank.");
                            break;
                        }

                        int[] marks = new int[6];
                        boolean validMarks = true;
                        int total = 0;
                        for (int i = 0; i < 6; i++) {
                            System.out.print("Semester " + (i + 1) + " percentage (0-100): ");
                            String input = sc.nextLine().trim();
                            try {
                                marks[i] = Integer.parseInt(input);
                                if (marks[i] < 0 || marks[i] > 100) {
                                    System.out.println("Marks must be between 0 and 100.");
                                    validMarks = false;
                                    break;
                                }
                                total += marks[i];
                            } catch (NumberFormatException e) {
                                System.out.println("Please enter a whole number.");
                                validMarks = false;
                                break;
                            }
                        }
                        if (!validMarks) break;

                        double average = total / 6.0;
                        System.out.print("Enter skills separated by commas: ");
                        String skillsInput = sc.nextLine();
                        Set<String> skills = new LinkedHashSet<>();
                        for (String skill : skillsInput.split(",")) {
                            String cleaned = skill.trim().toUpperCase(Locale.ROOT);
                            if (!cleaned.isBlank()) skills.add(cleaned);
                        }

                        boolean oldAutoCommit = con.getAutoCommit();
                        con.setAutoCommit(false);
                        try {
                            int studentId;
                            String studentSql = "INSERT INTO students(student_name, department) VALUES (?, ?)";
                            try (PreparedStatement ps = con.prepareStatement(studentSql, Statement.RETURN_GENERATED_KEYS)) {
                                ps.setString(1, studentName);
                                ps.setString(2, department);
                                ps.executeUpdate();
                                try (ResultSet keys = ps.getGeneratedKeys()) {
                                    if (!keys.next()) throw new SQLException("Student ID was not generated.");
                                    studentId = keys.getInt(1);
                                }
                            }

                            String markSql = "INSERT INTO student_semester_marks(student_id, semester_no, percentage) VALUES (?, ?, ?)";
                            try (PreparedStatement ps = con.prepareStatement(markSql)) {
                                for (int i = 0; i < marks.length; i++) {
                                    ps.setInt(1, studentId);
                                    ps.setInt(2, i + 1);
                                    ps.setInt(3, marks[i]);
                                    ps.addBatch();
                                }
                                ps.executeBatch();
                            }

                            String skillSql = "INSERT INTO student_skills(student_id, skill_name) VALUES (?, ?)";
                            try (PreparedStatement ps = con.prepareStatement(skillSql)) {
                                for (String skill : skills) {
                                    ps.setInt(1, studentId);
                                    ps.setString(2, skill);
                                    ps.addBatch();
                                }
                                if (!skills.isEmpty()) ps.executeBatch();
                            }

                            con.commit();
                            System.out.printf("Registration successful. Student ID: %d | Average: %.2f%%%n", studentId, average);
                        } catch (SQLException e) {
                            con.rollback();
                            System.out.println("Registration failed. All registration changes were rolled back. " + e.getMessage());
                        } finally {
                            con.setAutoCommit(oldAutoCommit);
                        }
                    }

                    case "2" -> {
                        boolean adminBack = false;
                        while (!adminBack) {
                            System.out.println("\nADMIN MENU (College Admin - ID 0)");
                            System.out.println("1. View all students");
                            System.out.println("2. Add a job");
                            System.out.println("3. View all jobs");
                            System.out.println("4. View all applications");
                            System.out.println("5. Update application status");
                            System.out.println("6. View reports");
                            System.out.println("0. Back to main menu");
                            System.out.print("Choose: ");
                            String adminChoice = sc.nextLine().trim();

                            switch (adminChoice) {
                                case "1" -> {
                                    String sql = "SELECT student_id, student_name, department FROM students ORDER BY student_id";
                                    try (PreparedStatement ps = con.prepareStatement(sql);
                                         ResultSet rs = ps.executeQuery()) {
                                        boolean found = false;
                                        while (rs.next()) {
                                            found = true;
                                            int id = rs.getInt("student_id");
                                            System.out.printf("%nID: %d | Name: %s | Department: %s%n",
                                                    id, rs.getString("student_name"), rs.getString("department"));

                                            try (PreparedStatement markPs = con.prepareStatement(
                                                    "SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
                                                markPs.setInt(1, id);
                                                try (ResultSet markRs = markPs.executeQuery()) {
                                                    int sum = 0, count = 0;
                                                    System.out.print("Marks: ");
                                                    while (markRs.next()) {
                                                        System.out.print(markRs.getInt("percentage") + (markRs.getInt("semester_no") < 6 ? ", " : ""));
                                                        sum += markRs.getInt("percentage");
                                                        count++;
                                                    }
                                                    if (count > 0) System.out.printf("| Average: %.2f%%%n", sum / (double) count);
                                                    else System.out.println("No marks found.");
                                                }
                                            }

                                            try (PreparedStatement skillPs = con.prepareStatement(
                                                    "SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
                                                skillPs.setInt(1, id);
                                                try (ResultSet skillRs = skillPs.executeQuery()) {
                                                    System.out.print("Skills: ");
                                                    boolean any = false;
                                                    while (skillRs.next()) {
                                                        if (any) System.out.print(", ");
                                                        System.out.print(skillRs.getString("skill_name"));
                                                        any = true;
                                                    }
                                                    if (!any) System.out.print("None");
                                                    System.out.println();
                                                }
                                            }
                                        }
                                        if (!found) System.out.println("No records found.");
                                    }
                                }
                                case "2" -> {
                                    System.out.print("Company name: ");
                                    String company = sc.nextLine().trim();
                                    System.out.print("Job title: ");
                                    String title = sc.nextLine().trim();
                                    System.out.print("Minimum average percentage (0-100): ");
                                    String minInput = sc.nextLine().trim();
                                    double minimum;
                                    try {
                                        minimum = Double.parseDouble(minInput);
                                        if (company.isBlank() || title.isBlank() || minimum < 0 || minimum > 100) {
                                            System.out.println("Invalid company, title, or percentage.");
                                            break;
                                        }
                                    } catch (NumberFormatException e) {
                                        System.out.println("Enter a valid percentage.");
                                        break;
                                    }

                                    String sql = "INSERT INTO jobs(company_name, job_title, min_percentage) VALUES (?, ?, ?)";
                                    try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                                        ps.setString(1, company);
                                        ps.setString(2, title);
                                        ps.setDouble(3, minimum);
                                        ps.executeUpdate();
                                        try (ResultSet keys = ps.getGeneratedKeys()) {
                                            if (keys.next()) System.out.println("Job added successfully. Job ID: " + keys.getInt(1));
                                            else System.out.println("Job inserted, but generated ID was not returned.");
                                        }
                                    }
                                }
                                case "3" -> {
                                    String sql = "SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id";
                                    try (PreparedStatement ps = con.prepareStatement(sql);
                                         ResultSet rs = ps.executeQuery()) {
                                        boolean found = false;
                                        while (rs.next()) {
                                            found = true;
                                            System.out.printf("Job ID: %d | %s | %s | Minimum: %.2f%%%n",
                                                    rs.getInt("job_id"), rs.getString("company_name"),
                                                    rs.getString("job_title"), rs.getDouble("min_percentage"));
                                        }
                                        if (!found) System.out.println("No records found.");
                                    }
                                }
                                case "4" -> {
                                    String sql = """
                                            SELECT a.application_id, a.student_id, s.student_name,
                                                   a.job_id, j.company_name, j.job_title, a.application_status
                                            FROM job_applications a
                                            JOIN students s ON s.student_id = a.student_id
                                            JOIN jobs j ON j.job_id = a.job_id
                                            ORDER BY a.application_id
                                            """;
                                    try (PreparedStatement ps = con.prepareStatement(sql);
                                         ResultSet rs = ps.executeQuery()) {
                                        boolean found = false;
                                        while (rs.next()) {
                                            found = true;
                                            System.out.printf("Application: %d | Student: %d - %s | Job: %d - %s (%s) | Status: %s%n",
                                                    rs.getInt("application_id"), rs.getInt("student_id"),
                                                    rs.getString("student_name"), rs.getInt("job_id"),
                                                    rs.getString("company_name"), rs.getString("job_title"),
                                                    rs.getString("application_status"));
                                        }
                                        if (!found) System.out.println("No records found.");
                                    }
                                }
                                case "5" -> {
                                    System.out.print("Application ID: ");
                                    String idInput = sc.nextLine().trim();
                                    System.out.print("New status (SELECTED/REJECTED): ");
                                    String status = sc.nextLine().trim().toUpperCase(Locale.ROOT);
                                    int applicationId;
                                    try {
                                        applicationId = Integer.parseInt(idInput);
                                        if (applicationId <= 0 || !(status.equals("SELECTED") || status.equals("REJECTED"))) {
                                            System.out.println("Invalid application ID or status.");
                                            break;
                                        }
                                    } catch (NumberFormatException e) {
                                        System.out.println("Application ID must be a number.");
                                        break;
                                    }

                                    String sql = "UPDATE job_applications SET application_status = ? WHERE application_id = ? AND application_status = 'PENDING'";
                                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                                        ps.setString(1, status);
                                        ps.setInt(2, applicationId);
                                        int updated = ps.executeUpdate();
                                        if (updated == 1) System.out.println("Application status updated to " + status + ".");
                                        else System.out.println("Application not found or it has already been decided.");
                                    }
                                }
                                case "6" -> {
                                    String totalsSql = """
                                            SELECT (SELECT COUNT(*) FROM students) AS total_students,
                                                   (SELECT COUNT(*) FROM jobs) AS total_jobs,
                                                   (SELECT COUNT(*) FROM job_applications) AS total_applications
                                            """;
                                    try (PreparedStatement ps = con.prepareStatement(totalsSql);
                                         ResultSet rs = ps.executeQuery()) {
                                        if (rs.next()) {
                                            System.out.println("Total students: " + rs.getInt("total_students"));
                                            System.out.println("Total jobs: " + rs.getInt("total_jobs"));
                                            System.out.println("Total applications: " + rs.getInt("total_applications"));
                                        }
                                    }

                                    int pending = 0, selected = 0, rejected = 0;
                                    String countSql = "SELECT application_status, COUNT(*) AS application_count FROM job_applications GROUP BY application_status";
                                    try (PreparedStatement ps = con.prepareStatement(countSql);
                                         ResultSet rs = ps.executeQuery()) {
                                        while (rs.next()) {
                                            String status = rs.getString("application_status");
                                            int count = rs.getInt("application_count");
                                            if ("PENDING".equals(status)) pending = count;
                                            else if ("SELECTED".equals(status)) selected = count;
                                            else if ("REJECTED".equals(status)) rejected = count;
                                        }
                                    }
                                    System.out.println("PENDING: " + pending);
                                    System.out.println("SELECTED: " + selected);
                                    System.out.println("REJECTED: " + rejected);
                                }
                                case "0" -> adminBack = true;
                                default -> System.out.println("Invalid choice. Try again.");
                            }
                        }
                    }

                    case "3" -> {
                        System.out.print("Enter your student ID: ");
                        String studentIdInput = sc.nextLine().trim();
                        int studentId;
                        try {
                            studentId = Integer.parseInt(studentIdInput);
                            if (studentId <= 0) {
                                System.out.println("Student ID must be positive.");
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Student ID must be numeric.");
                            break;
                        }

                        try (PreparedStatement ps = con.prepareStatement("SELECT student_id FROM students WHERE student_id = ?")) {
                            ps.setInt(1, studentId);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) {
                                    System.out.println("Student not found.");
                                    break;
                                }
                            }
                        }

                        boolean studentBack = false;
                        while (!studentBack) {
                            System.out.println("\nSTUDENT MENU (ID: " + studentId + ")");
                            System.out.println("1. View my profile");
                            System.out.println("2. View jobs");
                            System.out.println("3. Apply for a job");
                            System.out.println("4. View my applications");
                            System.out.println("0. Back to main menu");
                            System.out.print("Choose: ");
                            String studentChoice = sc.nextLine().trim();

                            switch (studentChoice) {
                                case "1" -> {
                                    String sql = "SELECT student_name, department FROM students WHERE student_id = ?";
                                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            if (rs.next()) {
                                                System.out.println("Name: " + rs.getString("student_name"));
                                                System.out.println("Department: " + rs.getString("department"));
                                            }
                                        }
                                    }
                                    try (PreparedStatement ps = con.prepareStatement(
                                            "SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            int sum = 0, count = 0;
                                            while (rs.next()) {
                                                System.out.println("Semester " + rs.getInt("semester_no") + ": " + rs.getInt("percentage") + "%");
                                                sum += rs.getInt("percentage");
                                                count++;
                                            }
                                            if (count == 6) System.out.printf("Average: %.2f%%%n", sum / 6.0);
                                        }
                                    }
                                    try (PreparedStatement ps = con.prepareStatement(
                                            "SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            System.out.print("Skills: ");
                                            boolean any = false;
                                            while (rs.next()) {
                                                if (any) System.out.print(", ");
                                                System.out.print(rs.getString("skill_name"));
                                                any = true;
                                            }
                                            if (!any) System.out.print("None");
                                            System.out.println();
                                        }
                                    }
                                }
                                case "2" -> {
                                    String sql = "SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id";
                                    try (PreparedStatement ps = con.prepareStatement(sql);
                                         ResultSet rs = ps.executeQuery()) {
                                        boolean found = false;
                                        while (rs.next()) {
                                            found = true;
                                            System.out.printf("Job ID: %d | Company: %s | Title: %s | Minimum: %.2f%%%n",
                                                    rs.getInt("job_id"), rs.getString("company_name"),
                                                    rs.getString("job_title"), rs.getDouble("min_percentage"));
                                        }
                                        if (!found) System.out.println("No jobs available.");
                                    }
                                }
                                case "3" -> {
                                    System.out.print("Enter Job ID: ");
                                    String jobInput = sc.nextLine().trim();
                                    int jobId;
                                    try {
                                        jobId = Integer.parseInt(jobInput);
                                        if (jobId <= 0) {
                                            System.out.println("Job ID must be positive.");
                                            break;
                                        }
                                    } catch (NumberFormatException e) {
                                        System.out.println("Job ID must be numeric.");
                                        break;
                                    }

                                    double studentAverage;
                                    try (PreparedStatement ps = con.prepareStatement(
                                            "SELECT AVG(percentage) AS average_percentage, COUNT(*) AS mark_count FROM student_semester_marks WHERE student_id = ?")) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            rs.next();
                                            if (rs.getInt("mark_count") != 6) {
                                                System.out.println("Student profile does not contain six semester marks.");
                                                break;
                                            }
                                            studentAverage = rs.getDouble("average_percentage");
                                        }
                                    }

                                    double minimum;
                                    try (PreparedStatement ps = con.prepareStatement("SELECT min_percentage FROM jobs WHERE job_id = ?")) {
                                        ps.setInt(1, jobId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            if (!rs.next()) {
                                                System.out.println("Job not found.");
                                                break;
                                            }
                                            minimum = rs.getDouble("min_percentage");
                                        }
                                    }

                                    if (studentAverage < minimum) {
                                        System.out.printf("Not eligible. Your average %.2f%% is below the required %.2f%%.%n",
                                                studentAverage, minimum);
                                        break;
                                    }

                                    String sql = "INSERT INTO job_applications(student_id, job_id, application_status) VALUES (?, ?, 'PENDING')";
                                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                                        ps.setInt(1, studentId);
                                        ps.setInt(2, jobId);
                                        ps.executeUpdate();
                                        System.out.println("Application submitted successfully. Status: PENDING");
                                    } catch (SQLIntegrityConstraintViolationException e) {
                                        System.out.println("You have already applied for this job.");
                                    }
                                }
                                case "4" -> {
                                    String sql = """
                                            SELECT a.application_id, j.job_title, j.company_name, a.application_status
                                            FROM job_applications a
                                            JOIN jobs j ON j.job_id = a.job_id
                                            WHERE a.student_id = ?
                                            ORDER BY a.application_id
                                            """;
                                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            boolean found = false;
                                            while (rs.next()) {
                                                found = true;
                                                System.out.printf("Application ID: %d | %s | %s | Status: %s%n",
                                                        rs.getInt("application_id"), rs.getString("company_name"),
                                                        rs.getString("job_title"), rs.getString("application_status"));
                                            }
                                            if (!found) System.out.println("No applications found.");
                                        }
                                    }
                                }
                                case "0" -> studentBack = true;
                                default -> System.out.println("Invalid choice. Try again.");
                            }
                        }
                    }

                    case "0" -> {
                        running = false;
                        System.out.println("Thank you for using Campus Placement Management System.");
                    }
                    default -> System.out.println("Invalid choice. Please select a valid option.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Could not connect to MySQL or complete the database operation.");
            System.out.println("Check that MySQL is running, the database exists, and DB credentials are correct.");
            System.out.println("Details: " + e.getMessage());
        } finally {
            sc.close();
        }
    }
}
