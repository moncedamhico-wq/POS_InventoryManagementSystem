package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.UserDao;
import com.scc.model.User;

import java.util.Scanner;

public class Authentication {

    private final UserDao userDao;
    private final ActivityLogDao logDao;
    private final Scanner sc;

    public Authentication(UserDao userDao, ActivityLogDao logDao, Scanner scanner) {
        this.userDao = userDao;
        this.logDao = logDao;
        this.sc = scanner;
    }

    public void start() {
        boolean running = true;
        while (running) {
            System.out.println("=============================================");
            System.out.println(" === SmartStock POS and Inventory System === ");
            System.out.println("=============================================");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.print("Select an Option: ");
            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1" -> handleLogin();
                case "2" -> {
                    System.out.print("Enter new Username: ");
                    String newUser = sc.nextLine().trim();
                    System.out.print("Enter Password: ");
                    String newPass = sc.nextLine();
                    System.out.print("Enter Fullname: ");
                    String newFullname = sc.nextLine().trim();

                    System.out.print("Select Role: [1] ADMIN [2] CASHIER [3] INVENTORY STAFF: ");
                    String roleChoice = sc.nextLine().trim();
                    String role = switch (roleChoice) {
                        case "1" -> "ADMIN";
                        case "2" -> "CASHIER";
                        case "3" -> "INVENTORY STAFF";
                        default -> null;
                    };

                    if (role != null) {
                        userDao.registerUser(newUser, newPass, newFullname, role);
                    } else {
                        System.out.println("Invalid Role Selection!");
                    }
                }
                case "3" -> {
                    running = false;
                    System.out.println("Exiting Program. THANK YOU FOR USING THE SYSTEM!");
                }
                default -> System.out.println("Invalid Option!");
            }
        }
    }

    private void handleLogin() {
        System.out.print("Enter Username: ");
        String username = sc.nextLine().trim();
        System.out.print("Enter Password: ");
        String password = sc.nextLine();

        User user = userDao.login(username, password);

        if (user != null) {
            logDao.logActivity(user.id(), user.username(), "USER_LOGIN");
            System.out.println(" > Welcome " + user.username() + " | ROLE: " + user.roles());

            switch (user.roles().toUpperCase()) {
                case "ADMIN" -> new AdminMenu(userDao, logDao, sc).display(user);
                case "INVENTORY STAFF" -> new InventoryStaffMenu(sc).display(user);
                case "CASHIER" -> new CashierMenu(sc).display(user);
                default -> System.out.println("Account roles not found!");
            }
        }
    }
}