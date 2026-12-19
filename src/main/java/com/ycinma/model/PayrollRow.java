package com.ycinma.model;

import java.time.LocalDate;

// Monthly salary line for one clerk
public class PayrollRow {
    private final long clerkId;
    private final String clerkName;
    private final String role;
    private double rate;
    private double hours;
    private double bonus;
    private double deduction;
    private LocalDate paidOn;

    public PayrollRow(long clerkId, String clerkName, String role, double rate, double hours,
                      double bonus, double deduction, LocalDate paidOn) {
        this.clerkId = clerkId;
        this.clerkName = clerkName;
        this.role = role;
        this.rate = rate;
        this.hours = hours;
        this.bonus = bonus;
        this.deduction = deduction;
        this.paidOn = paidOn;
    }

    public long getClerkId() { return clerkId; }
    public String getClerkName() { return clerkName; }
    public String getRole() { return role; }
    public double getRate() { return rate; }
    public double getHours() { return Math.round(hours * 100.0) / 100.0; }
    public double getBonus() { return bonus; }
    public void setBonus(double bonus) { this.bonus = bonus; }
    public double getDeduction() { return deduction; }
    public void setDeduction(double deduction) { this.deduction = deduction; }
    public LocalDate getPaidOn() { return paidOn; }
    public void setPaidOn(LocalDate paidOn) { this.paidOn = paidOn; }

    public double getBase() {
        return Math.round(hours * rate * 100.0) / 100.0;
    }

    public double getNet() {
        return Math.round((getBase() + bonus - deduction) * 100.0) / 100.0;
    }

    public String getStatus() {
        return paidOn == null ? "Pending" : "Paid " + paidOn;
    }
}
