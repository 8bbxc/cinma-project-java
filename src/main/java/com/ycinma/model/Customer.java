package com.ycinma.model;

import java.time.LocalDate;
import java.time.Period;

// Customer model
public class Customer {
    private long customerId;
    private String customerName;
    private String gender;
    private LocalDate birthdate;
    private String customerPhone;
    private int visits;
    private double spent;

    public Customer() {}

    public Customer(long customerId, String customerName, String gender, LocalDate birthdate, String customerPhone) {
        this.customerId = customerId;
        this.customerName = customerName;
        this.gender = gender;
        this.birthdate = birthdate;
        this.customerPhone = customerPhone;
    }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public LocalDate getBirthdate() { return birthdate; }
    public void setBirthdate(LocalDate birthdate) { this.birthdate = birthdate; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public int getVisits() { return visits; }
    public void setVisits(int visits) { this.visits = visits; }
    public double getSpent() { return spent; }
    public void setSpent(double spent) { this.spent = spent; }

    public int getAge() {
        return birthdate == null ? 0 : Period.between(birthdate, LocalDate.now()).getYears();
    }

    // Loyalty tier by money spent
    public String getTier() {
        if (spent >= 100) return "Gold";
        if (spent >= 40) return "Silver";
        return "Regular";
    }

    @Override
    public String toString() {
        return customerId + " - " + customerName;
    }
}
