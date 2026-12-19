package com.ycinma.model;

// Snack line inside the booking cart
public class CartItem {
    private final Snack snack;
    private int qty;

    public CartItem(Snack snack, int qty) {
        this.snack = snack;
        this.qty = qty;
    }

    public Snack getSnack() { return snack; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public String getName() { return snack.getSnackName(); }

    public double getLineTotal() {
        return Math.round(snack.getPrice() * qty * 100.0) / 100.0;
    }
}
