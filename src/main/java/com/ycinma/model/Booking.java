package com.ycinma.model;

import java.time.LocalDateTime;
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

    public Booking() {}

    public Booking(long bookingId, long customerId, String customerName, long ticketId,
                   String movieTitle, String seatLabel, String snacksText,
                   double totalPrice, LocalDateTime timestamp, boolean active) {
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
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getStatus() { return active ? "Active" : "Cancelled"; }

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
