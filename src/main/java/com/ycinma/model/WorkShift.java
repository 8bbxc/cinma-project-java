package com.ycinma.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

// Work shift for one clerk on one day
public class WorkShift {
    private final long shiftId;
    private final long clerkId;
    private final String clerkName;
    private final LocalDate workDate;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String status;

    public WorkShift(long shiftId, long clerkId, String clerkName, LocalDate workDate,
                     LocalTime startTime, LocalTime endTime, String status) {
        this.shiftId = shiftId;
        this.clerkId = clerkId;
        this.clerkName = clerkName;
        this.workDate = workDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public long getShiftId() { return shiftId; }
    public long getClerkId() { return clerkId; }
    public String getClerkName() { return clerkName; }
    public LocalDate getWorkDate() { return workDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getStatus() { return status; }

    public String getDay() {
        return workDate == null ? "-" : workDate.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US);
    }

    // Handles night shifts that pass midnight
    public double getHours() {
        if (startTime == null || endTime == null) return 0;
        long min = Duration.between(startTime, endTime).toMinutes();
        if (min <= 0) min += 24 * 60;
        return Math.round(min / 60.0 * 100.0) / 100.0;
    }

    public boolean isNow() {
        if (workDate == null || !"Scheduled".equals(status) && !"Done".equals(status)) return false;
        LocalTime now = LocalTime.now();
        if (workDate.equals(LocalDate.now())) {
            if (endTime.isAfter(startTime)) return !now.isBefore(startTime) && now.isBefore(endTime);
            return !now.isBefore(startTime);
        }
        if (workDate.plusDays(1).equals(LocalDate.now()) && endTime.isBefore(startTime)) {
            return now.isBefore(endTime);
        }
        return false;
    }
}
