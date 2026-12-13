package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ProductDao;
import com.scc.dao.SalesDao;
import com.scc.model.Product;
import com.scc.model.SaleItem;
import com.scc.model.SaleTransaction;
import com.scc.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class CashierMenu {
    private final Scanner scanner;
    private final ActivityLogDao logDao = new ActivityLogDao();
    private final ProductDao productDao = new ProductDao();
    private final SalesDao salesDao = new SalesDao();
    private final List<SaleItem> currentCart = new ArrayList<>();
    private User cashier;

    public CashierMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public void display(User cashier) {
        this.cashier = cashier;
        boolean loggedIn = true;

        while (loggedIn) {
            System.out.println("=============================================");
            System.out.println("========= >> CASHIER DASHBOARD << ==========");
            System.out.println("=============================================");
            System.out.println("1. Search and View Available Products");
            System.out.println("2. Register Customer Purchase (Add to Cart)");
            System.out.println("3. Create Sales Transactions (Checkout)");
            System.out.println("4. View Transaction Details and History");
            System.out.println("5. Update / Cancel Eligible Transaction");
            System.out.println("0. Logout");
            System.out.print("Select: ");
            String select = scanner.nextLine().trim();

            switch (select) {
                case "1" -> searchAndViewAvailableProducts();
                case "2" -> registerCustomerPurchase();
                case "3" -> createSalesTransaction(cashier);
                case "4" -> viewTransactionHistory();
                case "5" -> updateOrCancelTransaction(cashier);
                case "0" -> {
                    logDao.logActivity(cashier.id(), cashier.username(), "USER_LOGOUT");
                    loggedIn = false;
                }
                default -> System.out.println("Invalid selection. Please try again.");
            }
        }
    }

    private void displayProductsTable(List<Product> products, String title) {
        System.out.println("===================================" + title + "===================================");
        if (products.isEmpty()) {
            System.out.println("-> No Products Found");
            return;
        }
        String border = "+-----+---------------------+---------------------------------------------------------+---------------------------------+---------------------+---------------------+";
        System.out.println(border);
        System.out.printf("| %-3s | %-19s | %-55s | %-31s | %-19s | %-19s |\n", "ID", "Brand", "Item name", "Category", "Price", "Status");
        System.out.println(border);
        for (Product p : products) {
            System.out.printf("| %-3d | %-19s | %-55s | %-31s | %-19.2f | %-19s |\n",
                    p.p_id(), p.brand(), p.item_name(), p.category(), p.price(), p.p_status());
        }
        System.out.println(border);
    }

    private void searchAndViewAvailableProducts() {
        List<Product> available = productDao.getAllProducts().stream()
                .filter(p -> p.quantity() > 0 && !"DEACTIVATED".equalsIgnoreCase(p.p_status()))
                .toList();

        System.out.print("Enter keyword to search (brand, item name, or category, or press Enter for all): ");
        String query = scanner.nextLine().trim().toLowerCase();

        List<Product> filtered = query.isEmpty()
                ? available
                : available.stream()
                .filter(p -> p.brand().toLowerCase().contains(query)
                        || p.item_name().toLowerCase().contains(query)
                        || p.category().toLowerCase().contains(query))
                .toList();

        displayProductsTable(filtered, "AVAILABLE PRODUCTS");
    }

    private void registerCustomerPurchase() {
        List<Product> available = productDao.getAllProducts().stream()
                .filter(p -> p.quantity() > 0 && !"DEACTIVATED".equalsIgnoreCase(p.p_status()))
                .toList();

        displayProductsTable(available, "SELECT PRODUCT FOR PURCHASE");
        if (available.isEmpty()) {
            return;
        }

        int productId = readInt("Enter Product ID (or 0 to Cancel): ");
        if (productId == 0) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        Product selected = available.stream()
                .filter(p -> p.p_id() == productId)
                .findFirst()
                .orElse(null);

        if (selected == null) {
            System.out.println(" -> [ERROR] Product not found or unavailable.");
            return;
        }

        int qty = readInt("Enter Quantity (Max " + selected.quantity() + "): ");
        if (qty <= 0 || qty > selected.quantity()) {
            System.out.println(" -> [ERROR] Invalid quantity.");
            return;
        }

        currentCart.add(new SaleItem(selected.p_id(), selected.item_name(), qty, selected.price()));
        System.out.println(" -> Added " + qty + " x " + selected.item_name() + " to current purchase list.");
    }

    private void createSalesTransaction(User currentCashier) {
        if (currentCart.isEmpty()) {
            System.out.println(" -> Cart is empty. Use Option 2 to register items first.");
            return;
        }

        System.out.println("\n--- CURRENT CART ---");
        double total = 0;
        for (SaleItem item : currentCart) {
            System.out.printf("Product #%d | %-35s | Qty: %d | Price: %.2f | Subtotal: %.2f%n",
                    item.product_id(), item.item_name(), item.quantity(), item.unit_price(), item.subtotal());
            total += item.subtotal();
        }
        System.out.printf("TOTAL AMOUNT: %.2f%n", total);

        System.out.print("Enter Customer Name (or 'Walk-in'): ");
        String customerName = scanner.nextLine().trim();
        if (customerName.isEmpty()) {
            customerName = "Walk-in";
        }

        int saleId = salesDao.createSale(currentCashier.id(), currentCashier.username(), customerName, currentCart);
        if (saleId > 0) {
            currentCart.clear();
            logDao.logActivity(
                    currentCashier.id(),
                    currentCashier.username(),
                    "CREATED_SALE_#" + saleId + "_TOTAL_" + String.format("%.2f", total)
            );
            System.out.printf("-> [SUCCESS] Transaction #%d completed! Total: %.2f%n", saleId, total);
        } else {
            System.out.println("-> [ERROR] Checkout failed.");
        }
    }

    private void viewTransactionHistory() {
        List<SaleTransaction> transactions = salesDao.getAllTransactions();
        if (transactions.isEmpty()) {
            System.out.println("-> No Sales Transactions Found.");
            return;
        }

        String border = "+---------+--------------------+----------------------+-----------------+------------+--------------+";
        System.out.println(border);
        System.out.printf("| %-7s | %-18s | %-20s | %-15s | %-10s | %-12s |%n",
                "Sale ID", "Cashier", "Customer", "Total", "Status", "Date");
        System.out.println(border);
        for (SaleTransaction t : transactions) {
            System.out.printf("| %-7d | %-18s | %-20s | %-15.2f | %-10s | %-12s |%n",
                    t.sale_id(), t.cashier_username(), t.customer_name(), t.total_amount(),
                    t.status(), t.created_at() != null && t.created_at().length() >= 10 ? t.created_at().substring(0, 10) : "");
        }
        System.out.println(border);

        int saleId = readInt("Enter Sale ID to view line items (or 0 to go back): ");
        if (saleId > 0) {
            List<SaleItem> items = salesDao.getItemsBySaleId(saleId);
            if (items.isEmpty()) {
                System.out.println("-> No items found for Sale #" + saleId);
            } else {
                System.out.println("Items for Sale #" + saleId + ":");
                for (SaleItem item : items) {
                    System.out.printf("  - %s (x%d) @ %.2f = %.2f%n",
                            item.item_name(), item.quantity(), item.unit_price(), item.subtotal());
                }
            }
        }
    }

    private void updateOrCancelTransaction(User currentCashier) {
        int saleId = readInt("Enter Sale ID to Update/Cancel (or 0 to Cancel): ");
        if (saleId == 0) {
            return;
        }

        System.out.println("1. Update Customer Name");
        System.out.println("2. Cancel Transaction & Restore Stock");
        System.out.print("Select action: ");
        String action = scanner.nextLine().trim();

        switch (action) {
            case "1" -> {
                System.out.print("Enter New Customer Name: ");
                String newName = scanner.nextLine().trim();
                if (newName.isEmpty()) {
                    System.out.println("-> [ERROR] Customer name cannot be empty.");
                    return;
                }
                if (salesDao.updateCustomerName(saleId, newName)) {
                    logDao.logActivity(currentCashier.id(), currentCashier.username(), "UPDATED_SALE_#" + saleId);
                    System.out.println("-> [SUCCESS] Transaction #" + saleId + " updated.");
                } else {
                    System.out.println("-> [ERROR] Could not update transaction (must be COMPLETED).");
                }
            }
            case "2" -> {
                if (salesDao.cancelTransaction(saleId)) {
                    logDao.logActivity(currentCashier.id(), currentCashier.username(), "CANCELLED_SALE_#" + saleId);
                    System.out.println("-> [SUCCESS] Transaction #" + saleId + " cancelled and stock restored.");
                }
            }
            default -> System.out.println("Invalid selection.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}