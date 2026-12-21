package com.ycinma.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// Booking model
public class Booking {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private long bookingId;
    private long customerId;
    private String customerName;
    private long ticketId;
    private String movieTitle;
    private String seatLabel;
    private String snacksText;
    private double totalPrice;
    private LocalDateTime timestamp;
    private boolean active;
    private LocalTime screeningStart;
    private LocalTime screeningEnd;
    private String statusOverride;

    public Booking() {}

    public Booking(long bookingId, long customerId, String customerName, long ticketId,
                   String movieTitle, String seatLabel, String snacksText,
                   double totalPrice, LocalDateTime timestamp, boolean active) {
        this(bookingId, customerId, customerName, ticketId, movieTitle, seatLabel, snacksText,
                totalPrice, timestamp, active, null, null, null);
    }

    public Booking(long bookingId, long customerId, String customerName, long ticketId,
                   String movieTitle, String seatLabel, String snacksText,
                   double totalPrice, LocalDateTime timestamp, boolean active,
                   LocalTime screeningStart, LocalTime screeningEnd) {
        this(bookingId, customerId, customerName, ticketId, movieTitle, seatLabel, snacksText,
                totalPrice, timestamp, active, screeningStart, screeningEnd, null);
    }

    public Booking(long bookingId, long customerId, String customerName, long ticketId,
                   String movieTitle, String seatLabel, String snacksText,
                   double totalPrice, LocalDateTime timestamp, boolean active,
                   LocalTime screeningStart, LocalTime screeningEnd, String statusOverride) {
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.ticketId = ticketId;
        this.movieTitle = movieTitle;
        this.seatLabel = seatLabel;
        this.snacksText = snacksText;
        this.totalPrice = totalPrice;
        this.timestamp = timestamp;
        this.active = active;
        this.screeningStart = screeningStart;
        this.screeningEnd = screeningEnd;
        this.statusOverride = statusOverride;
    }

    public String getStatusOverride() { return statusOverride; }
    public void setStatusOverride(String statusOverride) {
        this.statusOverride = statusOverride;
        if ("Cancelled".equals(statusOverride)) {
            this.active = false;
        } else if ("Active".equals(statusOverride) || "Watched".equals(statusOverride)) {
            this.active = true;
        }
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    // True when not manually cancelled and booking date + screening end time have passed
    public boolean isWatched() {
        if ("Watched".equals(statusOverride)) return true;
        if ("Active".equals(statusOverride) || "Cancelled".equals(statusOverride)) return false;
        if (!active || timestamp == null) return false;
        LocalDateTime now = LocalDateTime.now();
        LocalDate bkDate = timestamp.toLocalDate();
        if (bkDate.isBefore(now.toLocalDate())) return true;
        if (bkDate.isAfter(now.toLocalDate())) return false;
        LocalTime effEnd;
        if (screeningEnd != null && screeningStart != null && screeningEnd.isAfter(screeningStart)) {
            effEnd = screeningEnd;
        } else if (screeningStart != null) {
            effEnd = screeningStart.plusHours(2);
        } else {
            effEnd = timestamp.toLocalTime().plusHours(2);
        }
        return !effEnd.isAfter(now.toLocalTime());
    }

    public String getStatus() {
        if (statusOverride != null && !statusOverride.isEmpty()) return statusOverride;
        if (!active) return "Cancelled";
        return isWatched() ? "Watched" : "Active";
    }

    public long getBookingId() { return bookingId; }
    public void setBookingId(long bookingId) { this.bookingId = bookingId; }
    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName == null ? "-" : customerName; }
    public long getTicketId() { return ticketId; }
    public void setTicketId(long ticketId) { this.ticketId = ticketId; }
    public String getMovieTitle() { return movieTitle == null ? "-" : movieTitle; }
    public String getSeatLabel() { return seatLabel == null ? "-" : seatLabel; }
    public String getSnacksText() { return snacksText == null || snacksText.isEmpty() ? "-" : snacksText; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getFormattedTime() {
        return timestamp == null ? "-" : timestamp.format(FMT);
    }
}
