package com.scc.model;

public record SaleTransaction(
        int sale_id,
        int cashier_id,
        String cashier_username,
        String customer_name,
        double total_amount,
        String status,
        String created_at
) {}