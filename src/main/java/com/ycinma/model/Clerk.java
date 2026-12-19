package com.ycinma.model;

import java.time.LocalDate;
import java.time.LocalTime;

// Clerk (employee) model
public class Clerk {
    private long clerkId;
    private String clerkName;
    private String clerkGender;
    private String clerkAddress;
    private LocalDate clerkBirthDate;
    private LocalTime shift;
    private String role;
    private double hourlyRate;

    public Clerk() {}

    public Clerk(long clerkId, String clerkName, String clerkGender, String clerkAddress,
                 LocalDate clerkBirthDate, LocalTime shift, String role, double hourlyRate) {
        this.clerkId = clerkId;
        this.clerkName = clerkName;
        this.clerkGender = clerkGender;
        this.clerkAddress = clerkAddress;
        this.clerkBirthDate = clerkBirthDate;
        this.shift = shift;
        this.role = role;
        this.hourlyRate = hourlyRate;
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
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public double getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(double hourlyRate) { this.hourlyRate = hourlyRate; }

    public String getShiftName() {
        if (shift == null) return "-";
        int h = shift.getHour();
        String name = h >= 6 && h < 14 ? "Morning" : (h >= 14 && h < 22 ? "Evening" : "Night");
        return name + " (" + shift + ")";
    }

    public int getAge() {
        return clerkBirthDate == null ? 0 : java.time.Period.between(clerkBirthDate, LocalDate.now()).getYears();
    }

    @Override
    public String toString() {
        return clerkName;
    }
}
