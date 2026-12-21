package com.ycinma.model;

import java.time.LocalDate;
import java.time.LocalTime;

// Clerk model
public class Clerk {
    private long clerkId;
    private String clerkName;
    private String clerkGender;
    private String clerkAddress;
    private LocalDate clerkBirthDate;
    private LocalTime shift;
    private Double salary;

    public Clerk() {}

    public Clerk(long clerkId, String clerkName, String clerkGender, String clerkAddress,
                 LocalDate clerkBirthDate, LocalTime shift) {
        this(clerkId, clerkName, clerkGender, clerkAddress, clerkBirthDate, shift, null);
    }

    public Clerk(long clerkId, String clerkName, String clerkGender, String clerkAddress,
                 LocalDate clerkBirthDate, LocalTime shift, Double salary) {
        this.clerkId = clerkId;
        this.clerkName = clerkName;
        this.clerkGender = clerkGender;
        this.clerkAddress = clerkAddress;
        this.clerkBirthDate = clerkBirthDate;
        this.shift = shift;
        this.salary = salary;
    }

    public long getClerkId() { return clerkId; }
    public void setClerkId(long clerkId) { this.clerkId = clerkId; }
    public String getClerkName() { return clerkName; }
    public void setClerkName(String clerkName) { this.clerkName = clerkName; }
    public String getClerkGender() { return clerkGender; }
    public void setClerkGender(String clerkGender) { this.clerkGender = clerkGender; }
    public String getClerkAddress() { return clerkAddress; }
    public void setClerkAddress(String clerkAddress) { this.clerkAddress = clerkAddress; }
    public LocalDate getClerkBirthDate() { return clerkBirthDate; }
    public void setClerkBirthDate(LocalDate clerkBirthDate) { this.clerkBirthDate = clerkBirthDate; }
    public LocalTime getShift() { return shift; }
    public void setShift(LocalTime shift) { this.shift = shift; }

    public String getShiftPeriod() {
        if (shift == null) return "-";
        int h = shift.getHour();
        if (h >= 6 && h < 14) return "Morning (" + shift.withSecond(0) + ")";
        if (h >= 14 && h < 22) return "Evening (" + shift.withSecond(0) + ")";
        return "Night (" + shift.withSecond(0) + ")";
    }

    public Double getSalary() { return salary; }
    public void setSalary(Double salary) { this.salary = salary; }

    public double getMonthlySalary() {
        if (salary != null && salary >= 0) return salary;
        if (shift == null) return 750.0;
        int h = shift.getHour();
        if (h >= 6 && h < 14) return 800.0;
        if (h >= 14 && h < 22) return 850.0;
        return 920.0; // night shift allowance
    }
}
