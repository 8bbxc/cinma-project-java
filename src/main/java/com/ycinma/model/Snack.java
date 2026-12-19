package com.ycinma.model;

// Snack model
public class Snack {
    private long snackId;
    private String snackName;
    private String category;
    private double price;
    private int sold;

    public Snack() {}

    public Snack(long snackId, String snackName, String category, double price) {
        this.snackId = snackId;
        this.snackName = snackName;
        this.category = category;
        this.price = price;
    }

    public long getSnackId() { return snackId; }
    public void setSnackId(long snackId) { this.snackId = snackId; }
    public String getSnackName() { return snackName; }
    public void setSnackName(String snackName) { this.snackName = snackName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getSold() { return sold; }
    public void setSold(int sold) { this.sold = sold; }

    public double getRevenue() {
        return Math.round(sold * price * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return snackName;
    }
}
