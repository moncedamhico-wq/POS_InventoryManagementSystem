package com.scc.dao;

import com.scc.model.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductDao {

    public boolean addProduct(Product p) {
        String sql = "INSERT INTO products(brand, item_name, category, price, quantity, p_status) VALUES(?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, p.brand());
            pstmt.setString(2, p.item_name());
            pstmt.setString(3, p.category());
            pstmt.setDouble(4, p.price());
            pstmt.setInt(5, p.quantity());
            pstmt.setString(6, p.p_status());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to add Products: " + e.getMessage());
            return false;
        }
    }

    public List<Product> getAllProducts() {
        List<Product> productList = new ArrayList<>();

        String sql = "SELECT p_id, brand, item_name, category, price, quantity, p_status FROM products";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                productList.add(new Product(
                        rs.getInt("p_id"),
                        rs.getString("brand"),
                        rs.getString("item_name"),
                        rs.getString("category"),
                        rs.getDouble("price"),
                        rs.getInt("quantity"),
                        rs.getString("p_status")
                ));
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed Fetching Products: " + e.getMessage());
        }
        return productList;
    }

    public List<Product> getProductsByStatus(String productStatus) {
        List<Product> productList = new ArrayList<>();

        String sql = "SELECT p_id, brand, item_name, category, price, quantity, p_status FROM products WHERE p_status = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productStatus);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    productList.add(new Product(
                            rs.getInt("p_id"),
                            rs.getString("brand"),
                            rs.getString("item_name"),
                            rs.getString("category"),
                            rs.getDouble("price"),
                            rs.getInt("quantity"),
                            rs.getString("p_status")
                    ));
                }
            }
        } catch (SQLException e) {
                System.err.println("[ERROR] Failed Fetching Products: " + e.getMessage());
        }
        return productList;
    }
    public List<Product> getProductsByBrandAndCategory(String brand, String category) {
        List<Product> productList = new ArrayList<>();

        String sql = "SELECT p_id, brand, item_name, category, price, quantity, p_status FROM products WHERE brand = ? AND category = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, brand);
            pstmt.setString(2, category);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    productList.add(new Product(
                            rs.getInt("p_id"),
                            rs.getString("brand"),
                            rs.getString("item_name"),
                            rs.getString("category"),
                            rs.getDouble("price"),
                            rs.getInt("quantity"),
                            rs.getString("p_status")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed Fetching Products: " + e.getMessage());
        }
        return productList;
    }

    public boolean updateProductQuantityAndStatus(int productID, int newQuantity, String newProductStatus) {
        String sql = "UPDATE products SET quantity = ?, p_status = ? WHERE p_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (newQuantity < 0) {
                System.out.println(" -> [ERROR] Quantity cannot be negative.");
                return false;
            }

            pstmt.setInt(1, newQuantity);
            pstmt.setString(2, newProductStatus.trim().toUpperCase());
            pstmt.setInt(3, productID);

            int rowsUpdated = pstmt.executeUpdate();

            if (rowsUpdated > 0) {
                System.out.println(" -> Product ID: " + productID + " UPDATED SUCCESSFULLY!");
                return true;
            } else {
                System.out.println(" -> PRODUCT ID NOT FOUND.");
                return false;
            }
        } catch (NumberFormatException e) {
            System.err.println(" -> [ERROR] Invalid quantity format: " + newQuantity);
            return false;
        } catch (SQLException e) {
            System.err.println("Error Updating Product: " + e.getMessage());
            return false;
        }
    }

    public boolean deactivateProducts(int p_id, String newStatus) {
        String sql = "UPDATE products SET p_status = ? WHERE p_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newStatus.toUpperCase());
            pstmt.setInt(2, p_id);

            int rowsUpdated = pstmt.executeUpdate();

            if (rowsUpdated > 0) {
                System.out.println(" -> Product ID: " + p_id + " DEACTIVATED SUCCESSFULLY!");
                return true;
            } else {
                System.out.println(" -> PRODUCT ID NOT FOUND.");
                return false;
            }
        } catch (SQLException e) {
            System.err.println("Error Deactivating Product: " + e.getMessage());
            return false;
        }
    }

    public boolean adjustProductQuantity(int productID, int deltaQuantity, String updatedStatus) {
        String selectSql = "SELECT quantity, p_status FROM products WHERE p_id = ?";
        String updateSql = "UPDATE products SET quantity = ?, p_status = ? WHERE p_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {

            selectStmt.setInt(1, productID);
            int currentQty;
            String currentStatus;

            try (ResultSet rs = selectStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println(" -> PRODUCT ID NOT FOUND.");
                    return false;
                }
                currentQty = rs.getInt("quantity");
                currentStatus = rs.getString("p_status");
            }

            int newQuantity = currentQty + deltaQuantity;
            if (newQuantity < 0) {
                System.out.println(" -> [ERROR] Resulting quantity cannot be negative (Current: " + currentQty + ").");
                return false;
            }

            String finalStatus = (updatedStatus != null && !updatedStatus.isBlank())
                    ? updatedStatus.trim().toUpperCase()
                    : currentStatus;

            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setInt(1, newQuantity);
                updateStmt.setString(2, finalStatus);
                updateStmt.setInt(3, productID);
                return updateStmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to adjust product stock: " + e.getMessage());
            return false;
        }
    }
}