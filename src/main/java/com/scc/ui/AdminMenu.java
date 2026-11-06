package com.scc.ui;

import com.scc.doa.ActivityLogDao;
import com.scc.doa.UserDoa;
import com.scc.model.ActivityLog;
import com.scc.model.User;

import java.util.List;
import java.util.Scanner;

public class AdminMenu {
    private final Scanner scanner;
    private final UserDoa userDoa;
    private final ActivityLogDao logDao;
    private final User admin;

    public AdminMenu(Scanner scanner, UserDoa userDoa, User admin) {
        this.scanner = scanner;
        this.userDoa = userDoa;
        this.logDao = new ActivityLogDao();
        this.admin = admin;
    }

    public void show() {
        boolean running = true;
        while (running) {
            System.out.println("\n===== ADMIN MENU (" + admin.getFullName() + ") =====");
            System.out.println("1. View all users");
            System.out.println("2. Approve pending users");
            System.out.println("3. Update user role / status");
            System.out.println("4. View System Audit Logs");
            System.out.println("5. Logout");
            System.out.print("Choose: ");

            switch (scanner.nextLine().trim()) {
                case "1" -> viewAllUsers();
                case "2" -> approvePendingUsers();
                case "3" -> updateUser();
                case "4" -> viewAuditLogsMenu();
                case "5" -> running = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void viewAllUsers() {
        List<User> users = userDoa.getAllUsers();
        System.out.printf("%-5s %-15s %-25s %-8s %-10s%n", "ID", "Username", "Full name", "Role", "Status");
        System.out.println("-".repeat(67));
        for (User u : users) {
            System.out.printf("%-5d %-15s %-25s %-8s %-10s%n",
                    u.getId(), u.getUsername(), u.getFullName(), u.getRoles(), u.getStatus());
        }
    }

    private void approvePendingUsers() {
        List<User> pendingUsers = userDoa.getPendingUsers();
        if (pendingUsers.isEmpty()) {
            System.out.println("No pending users to approve.");
            return;
        }

        System.out.println("\n===== PENDING USERS =====");
        System.out.printf("%-5s %-15s %-25s %-8s%n", "ID", "Username", "Full name", "Role");
        System.out.println("-".repeat(56));
        for (User u : pendingUsers) {
            System.out.printf("%-5d %-15s %-25s %-8s%n",
                    u.getId(), u.getUsername(), u.getFullName(), u.getRoles());
        }

        int userId = readIntInput("Enter User ID to approve (or 0 to cancel): ");
        if (userId == 0) return;

        boolean success = userDoa.approveUser(admin.getId(), userId);
        if (success) {
            System.out.println("User successfully approved!");
        } else {
            System.out.println("Failed to approve user. Check ID.");
        }
    }

    private void updateUser() {
        List<User> users = userDoa.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }

        System.out.println("\n===== SELECT USER TO UPDATE =====");
        viewAllUsers();

        int userId = readIntInput("Enter selected ID to update (or 0 to cancel): ");
        if (userId == 0) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        if (userId == admin.getId()) {
            System.out.println(" -> [WARNING] Modifying current active Admin is restricted");
            return;
        }

        String newRole = readValidRole();
        if (newRole == null) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        String newStatus = readValidStatus();
        if (newStatus == null) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        userDoa.updateUserAndStatus(admin.getId(), userId, newRole, newStatus);
    }

    private void viewAuditLogsMenu() {
        boolean inLogMenu = true;
        while (inLogMenu) {
            System.out.println("\n===== SYSTEM AUDIT LOGS =====");
            System.out.println("1. View All System Logs");
            System.out.println("2. Filter Logs by User ID");
            System.out.println("3. Clear Historical Logs");
            System.out.println("4. Back to Admin Menu");
            System.out.print("Choose option: ");

            switch (scanner.nextLine().trim()) {
                case "1" -> renderLogTable(logDao.getAllLogs());
                case "2" -> {
                    int targetUserId = readIntInput("Enter User ID to filter by: ");
                    renderLogTable(logDao.getLogsByUserId(targetUserId));
                }
                case "3" -> {
                    System.out.print("Are you sure you want to clear all logs? (Y/N): ");
                    String confirm = scanner.nextLine().trim();
                    if ("Y".equalsIgnoreCase(confirm)) {
                        if (logDao.clearAllLogs()) {
                            logDao.logAction(admin.getId(), "LOGS_CLEARED", "Admin ID " + admin.getId() + " cleared system activity logs.");
                            System.out.println("All historical logs cleared successfully.");
                        }
                    } else {
                        System.out.println("Clear operation cancelled.");
                    }
                }
                case "4" -> inLogMenu = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void renderLogTable(List<ActivityLog> logs) {
        if (logs.isEmpty()) {
            System.out.println("No log entries found.");
            return;
        }

        System.out.println("\n" + "=".repeat(102));
        System.out.printf("%-5s | %-8s | %-18s | %-38s | %-20s%n", "ID", "User ID", "Action Type", "Description", "Timestamp");
        System.out.println("-".repeat(102));
        for (ActivityLog log : logs) {
            System.out.printf("%-5d | %-8d | %-18s | %-38s | %-20s%n",
                    log.getId(),
                    log.getUserId(),
                    log.getActionType(),
                    log.getDescription(),
                    log.getTimestamp() != null ? log.getTimestamp().toString() : "N/A");
        }
        System.out.println("=".repeat(102));
    }

    private int readIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("-> [ERROR] Please enter a valid numeric ID.");
            }
        }
    }

    private String readValidRole() {
        while (true) {
            System.out.print("Enter Role [1] USER [2] ADMIN [0 to cancel]: ");
            String role = scanner.nextLine().trim().toUpperCase();
            if (role.equals("0") || role.equals("CANCEL")) return null;
            if (role.equals("1") || role.equals("USER")) return "USER";
            if (role.equals("2") || role.equals("ADMIN")) return "ADMIN";
            System.out.println("-> [ERROR] Invalid role. Must be 1 (USER) or 2 (ADMIN).");
        }
    }

    private String readValidStatus() {
        while (true) {
            System.out.print("Enter Status (APPROVED / PENDING) [0 to cancel]: ");
            String status = scanner.nextLine().trim().toUpperCase();
            if (status.equals("0") || status.equals("CANCEL")) return null;
            if (status.equals("APPROVED") || status.equals("PENDING")) return status;
            System.out.println("-> [ERROR] Invalid status. Must be APPROVED or PENDING.");
        }
    }
}