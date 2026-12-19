package com.ycinma.model;

import java.time.LocalDate;

// Customer model
public class Customer {
    private long customerId;
    private String customerName;
    private String gender;
    private LocalDate birthdate;
    private String customerPhone;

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

    public int getAge() {
        return birthdate == null ? 0 : java.time.Period.between(birthdate, LocalDate.now()).getYears();
    }
}
