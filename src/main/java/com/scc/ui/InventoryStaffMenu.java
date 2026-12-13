package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ProductDao;
import com.scc.model.Product;
import com.scc.model.User;

import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

public class InventoryStaffMenu {
    private final Scanner scanner;
    private final ProductDao productDao = new ProductDao();
    private final ActivityLogDao logDao = new ActivityLogDao();
    private User Inventorystaff;

    public InventoryStaffMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public void display(User inventorystaff) {
        this.Inventorystaff = inventorystaff;
        boolean loggedin = true;
        while (loggedin) {
            System.out.println("=============================================");
            System.out.println("====== >> INVENTORY STAFF DASHBOARD << ======");
            System.out.println("=============================================");
            System.out.println("1. Add New Products");
            System.out.println("2. View product and inventory information.");
            System.out.println("3. Sort Products");
            System.out.println("4. Update product prices and stock quantities.");
            System.out.println("5. Record stock additions or adjustments.");
            System.out.println("6. View low-stock information");
            System.out.println("7. Deactivate discontinued products.");
            System.out.println("0. Logout");
            System.out.print("Select: ");
            String select = scanner.nextLine().trim();

            switch (select) {
                case "1" -> addProducts();
                case "2" -> viewAllProducts();
                case "3" -> sortProducts();
                case "4" -> updateProduct(Inventorystaff);
                case "5" -> recordStockAdjustment(Inventorystaff);
                case "6" -> viewLowOnStockProducts();
                case "7" -> deactivateDiscontinuedProduct(Inventorystaff);
                case "0" -> {
                    logDao.logActivity(inventorystaff.id(), inventorystaff.username(), "USER_LOGOUT");
                    loggedin = false;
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

    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double value = Double.parseDouble(scanner.nextLine().trim());
                if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                    return value;
                }
                System.out.println("Please enter a valid number.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("This field is required.");
        }
    }

    private void addProducts() {
        System.out.println(" ----- ADDING A PRODUCT ----- ");
        String brand = readText("Enter Brand: ");
        String itemName = readText("Enter Item Name: ");
        String category = readText("Enter Category: ");
        double price = readDouble("Enter Price: ");
        int qty = readInt("Enter Quantity: ");

        if (price < 0 || qty < 0) {
            System.out.println("[ERROR] Values cannot be negative.");
            return;
        }
        if (brand.isEmpty() || itemName.isEmpty() || category.isEmpty()) {
            System.out.println("[ERROR] Values cannot be empty.");
            return;
        }

        Product product = new Product(brand, itemName, category, price, qty);
        boolean saved = productDao.addProduct(product);

        if (saved) {
            logDao.logActivity(
                    Inventorystaff.id(),
                    Inventorystaff.username(),
                    "PRODUCT_ADDED: " + itemName + " (" + brand + ")"
            );
            System.out.println("Product added successfully.");
        } else {
            System.out.println("[ERROR] Failed to add product.");
        }
    }

    private void sortProducts() {
        List<Product> products = productDao.getAllProducts();
        if (products.isEmpty()) {
            System.out.println("-> No Products Found");
            return;
        }

        System.out.println("Sort by:");
        System.out.println("1. ID (Ascending)");
        System.out.println("2. Item Name (A-Z)");
        System.out.println("3. Brand (A-Z)");
        System.out.println("4. Price (Low to High)");
        System.out.println("5. Price (High to Low)");
        System.out.println("6. Quantity (Low to High)");
        System.out.print("Select sort option: ");
        String choice = scanner.nextLine().trim();

        Comparator<Product> comparator = switch (choice) {
            case "1" -> Comparator.comparingInt(Product::p_id);
            case "2" -> Comparator.comparing(Product::item_name, String.CASE_INSENSITIVE_ORDER);
            case "3" -> Comparator.comparing(Product::brand, String.CASE_INSENSITIVE_ORDER);
            case "4" -> Comparator.comparingDouble(Product::price);
            case "5" -> Comparator.comparingDouble(Product::price).reversed();
            case "6" -> Comparator.comparingInt(Product::quantity);
            default -> {
                System.out.println("Invalid sort option. Showing by ID.");
                yield Comparator.comparingInt(Product::p_id);
            }
        };

        List<Product> sorted = products.stream()
                .sorted(comparator)
                .toList();
        displayProductsTable(sorted, "SORTED PRODUCTS");
    }

    private void updateProduct(User inventoryStaff) {
        List<Product> products = productDao.getAllProducts();
        displayProductsTable(products, "SELECT PRODUCT TO UPDATE");

        if (products.isEmpty()) {
            return;
        }

        int productID = readInt("Enter Product ID to Update (or 0 to Cancel): ");
        if (productID == 0) {
            System.out.println(" -> Operation Cancelled");
            return;
        }

        int newQuantity;
        do {
            newQuantity = readInt("Enter new Quantity: ");
            if (newQuantity < 0) {
                System.out.println("[ERROR] Quantity cannot be negative.");
            }
        } while (newQuantity < 0);

        String newStatus = readText("Enter Stock Status: ").toUpperCase();

        boolean updated = productDao.updateProductQuantityAndStatus(productID, newQuantity, newStatus);
        if (updated) {
            logDao.logActivity(
                    inventoryStaff.id(),
                    inventoryStaff.username(),
                    "UPDATED_PRODUCT_" + productID + "_TO_" + newStatus + "_QTY_" + newQuantity
            );
            System.out.println("-> [SUCCESS] Product ID " + productID + " updated successfully.");
        } else {
            System.out.println("-> [ERROR] Failed to update Product ID " + productID + ".");
        }
    }

    private void viewAllProducts() {
        displayProductsTable(productDao.getAllProducts(), "ALL PRODUCTS LISTED");
    }

    private void viewLowOnStockProducts() {
        int threshold = 20;
        List<Product> lowStockProducts = productDao.getAllProducts().stream()
                .filter(p -> p.quantity() < threshold)
                .toList();
        displayProductsTable(lowStockProducts, "ALL LOW ON STOCK PRODUCTS");
    }

    private void recordStockAdjustment(User inventoryStaff) {
        List<Product> products = productDao.getAllProducts();
        displayProductsTable(products, "SELECT PRODUCT FOR STOCK ADJUSTMENT");

        if (products.isEmpty()) {
            return;
        }

        int productID = readInt("Enter Product ID (or 0 to Cancel): ");
        if (productID == 0) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        int adjustment = readInt("Enter Stock Adjustment (+ to add, - to deduct, 0 to cancel): ");
        if (adjustment == 0) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        String optionalStatus = readText("Enter New Status (or type SAME to keep current): ").trim();
        String statusToApply = optionalStatus.equalsIgnoreCase("SAME") ? null : optionalStatus.toUpperCase();

        boolean adjusted = productDao.adjustProductQuantity(productID, adjustment, statusToApply);
        if (adjusted) {
            String sign = adjustment > 0 ? "+" : "";
            logDao.logActivity(
                    inventoryStaff.id(),
                    inventoryStaff.username(),
                    "STOCK_ADJUSTED_PRODUCT_" + productID + "_" + sign + adjustment
            );
            System.out.println("-> [SUCCESS] Stock adjusted for Product ID " + productID + ".");
        } else {
            System.out.println("-> [ERROR] Stock adjustment failed for Product ID " + productID + ".");
        }
    }

    private void deactivateDiscontinuedProduct(User inventoryStaff) {
        int threshold = 0;
        List<Product> products = productDao.getAllProducts().stream()
                .filter(product -> product.quantity() == threshold)
                .toList();
        displayProductsTable(products, "SELECT PRODUCT TO DEACTIVATE");

        if (products.isEmpty()) {
            return;
        }

        int productID = readInt("Enter Product ID to Deactivate (or 0 to Cancel): ");
        if (productID == 0) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        boolean deactivated = productDao.deactivateProducts(productID, "DEACTIVATED");
        if (deactivated) {
            logDao.logActivity(
                    inventoryStaff.id(),
                    inventoryStaff.username(),
                    "DEACTIVATED_PRODUCT_" + productID
            );
        }
    }
}