package com.scc.dao;

import com.scc.model.SaleItem;
import com.scc.model.SaleTransaction;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SalesDao {

    public int createSale(int cashierId, String cashierUsername, String customerName, List<SaleItem> items) {
        if (items == null || items.isEmpty()) {
            return -1;
        }

        double totalAmount = items.stream().mapToDouble(SaleItem::subtotal).sum();

        String insertSaleSql = """
                INSERT INTO sales_transactions(cashier_id, cashier_username, customer_name, total_amount, status)
                VALUES(?, ?, ?, ?, 'COMPLETED')
                """;
        String checkProductSql = "SELECT quantity, p_status FROM products WHERE p_id = ?";
        String deductStockSql = "UPDATE products SET quantity = quantity - ? WHERE p_id = ?";
        String insertItemSql = """
                INSERT INTO sale_items(sale_id, product_id, item_name, quantity, unit_price, subtotal)
                VALUES(?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                for (SaleItem item : items) {
                    try (PreparedStatement checkStmt = conn.prepareStatement(checkProductSql)) {
                        checkStmt.setInt(1, item.product_id());
                        try (ResultSet rs = checkStmt.executeQuery()) {
                            if (!rs.next()) {
                                conn.rollback();
                                System.out.println(" -> [ERROR] Product ID " + item.product_id() + " not found.");
                                return -1;
                            }
                            int availableQty = rs.getInt("quantity");
                            String status = rs.getString("p_status");
                            if ("DEACTIVATED".equalsIgnoreCase(status)) {
                                conn.rollback();
                                System.out.println(" -> [ERROR] Product '" + item.item_name() + "' is deactivated.");
                                return -1;
                            }
                            if (availableQty < item.quantity()) {
                                conn.rollback();
                                System.out.println(" -> [ERROR] Insufficient stock for '" + item.item_name()
                                        + "' (Available: " + availableQty + ").");
                                return -1;
                            }
                        }
                    }

                    try (PreparedStatement deductStmt = conn.prepareStatement(deductStockSql)) {
                        deductStmt.setInt(1, item.quantity());
                        deductStmt.setInt(2, item.product_id());
                        deductStmt.executeUpdate();
                    }
                }

                int saleId;
                try (PreparedStatement saleStmt = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                    saleStmt.setInt(1, cashierId);
                    saleStmt.setString(2, cashierUsername);
                    saleStmt.setString(3, customerName);
                    saleStmt.setDouble(4, totalAmount);
                    saleStmt.executeUpdate();

                    try (ResultSet keys = saleStmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            conn.rollback();
                            return -1;
                        }
                        saleId = keys.getInt(1);
                    }
                }

                try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql)) {
                    for (SaleItem item : items) {
                        itemStmt.setInt(1, saleId);
                        itemStmt.setInt(2, item.product_id());
                        itemStmt.setString(3, item.item_name());
                        itemStmt.setInt(4, item.quantity());
                        itemStmt.setDouble(5, item.unit_price());
                        itemStmt.setDouble(6, item.subtotal());
                        itemStmt.addBatch();
                    }
                    itemStmt.executeBatch();
                }

                conn.commit();
                return saleId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed creating sale transaction: " + e.getMessage());
            return -1;
        }
    }

    public List<SaleTransaction> getAllTransactions() {
        List<SaleTransaction> list = new ArrayList<>();
        String sql = """
                SELECT sale_id, cashier_id, cashier_username, customer_name, total_amount, status, created_at
                FROM sales_transactions
                ORDER BY sale_id DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new SaleTransaction(
                        rs.getInt("sale_id"),
                        rs.getInt("cashier_id"),
                        rs.getString("cashier_username"),
                        rs.getString("customer_name"),
                        rs.getDouble("total_amount"),
                        rs.getString("status"),
                        rs.getString("created_at")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed loading transactions: " + e.getMessage());
        }
        return list;
    }

    public List<SaleItem> getItemsBySaleId(int saleId) {
        List<SaleItem> items = new ArrayList<>();
        String sql = """
                SELECT item_id, sale_id, product_id, item_name, quantity, unit_price, subtotal
                FROM sale_items
                WHERE sale_id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, saleId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    items.add(new SaleItem(
                            rs.getInt("item_id"),
                            rs.getInt("sale_id"),
                            rs.getInt("product_id"),
                            rs.getString("item_name"),
                            rs.getInt("quantity"),
                            rs.getDouble("unit_price"),
                            rs.getDouble("subtotal")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed loading sale items: " + e.getMessage());
        }
        return items;
    }

    public boolean updateCustomerName(int saleId, String newCustomerName) {
        String sql = "UPDATE sales_transactions SET customer_name = ? WHERE sale_id = ? AND status = 'COMPLETED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newCustomerName);
            pstmt.setInt(2, saleId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed updating transaction: " + e.getMessage());
            return false;
        }
    }

    public boolean cancelTransaction(int saleId) {
        String getStatusSql = "SELECT status FROM sales_transactions WHERE sale_id = ?";
        String restoreStockSql = "UPDATE products SET quantity = quantity + ? WHERE p_id = ?";
        String markCancelledSql = "UPDATE sales_transactions SET status = 'CANCELLED' WHERE sale_id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String currentStatus;
                try (PreparedStatement statusStmt = conn.prepareStatement(getStatusSql)) {
                    statusStmt.setInt(1, saleId);
                    try (ResultSet rs = statusStmt.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            System.out.println(" -> Transaction ID not found.");
                            return false;
                        }
                        currentStatus = rs.getString("status");
                    }
                }

                if (!"COMPLETED".equalsIgnoreCase(currentStatus)) {
                    conn.rollback();
                    System.out.println(" -> Only COMPLETED transactions can be cancelled (Current: " + currentStatus + ").");
                    return false;
                }

                List<SaleItem> items = getItemsBySaleId(saleId);
                try (PreparedStatement restoreStmt = conn.prepareStatement(restoreStockSql)) {
                    for (SaleItem item : items) {
                        restoreStmt.setInt(1, item.quantity());
                        restoreStmt.setInt(2, item.product_id());
                        restoreStmt.addBatch();
                    }
                    restoreStmt.executeBatch();
                }

                try (PreparedStatement cancelStmt = conn.prepareStatement(markCancelledSql)) {
                    cancelStmt.setInt(1, saleId);
                    cancelStmt.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed cancelling transaction: " + e.getMessage());
            return false;
        }
    }
}