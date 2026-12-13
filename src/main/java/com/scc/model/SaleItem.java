package com.scc.model;

public record SaleItem(
        int item_id,
        int sale_id,
        int product_id,
        String item_name,
        int quantity,
        double unit_price,
        double subtotal
) {
    public SaleItem(int product_id, String item_name, int quantity, double unit_price) {
        this(0, 0, product_id, item_name, quantity, unit_price, quantity * unit_price);
    }
}