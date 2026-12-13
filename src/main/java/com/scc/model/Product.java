package com.scc.model;

public record Product(
        int p_id,
        String brand,
        String item_name,
        String category,
        double price,
        int quantity,
        String p_status
) {
    public Product(String brand, String item_name, String category, double price, int quantity) {
        this(0, brand, item_name, category, price, quantity, "ON STOCK");
    }

    @Override
    public String toString() {
        return String.format(
                "[%d] Brand: %s | Item: %s | Category: %s | Price: %.2f | Qty: %d | Status: %s",
                p_id, brand, item_name, category, price, quantity, p_status
        );
    }
}