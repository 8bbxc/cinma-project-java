package com.ycinma.model;

import java.time.LocalDateTime;

// Booking model
public class Booking {
    private long bookingId;
    private long customerId;
    private long ticketId;
    private double totalPrice;
    private LocalDateTime timestamp;

    public Booking() {}

    public Booking(long bookingId, long customerId, long ticketId, double totalPrice, LocalDateTime timestamp) {
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.ticketId = ticketId;
        this.totalPrice = totalPrice;
        this.timestamp = timestamp;
    }

    public long getBookingId() { return bookingId; }
    public void setBookingId(long bookingId) { this.bookingId = bookingId; }
    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }
    public long getTicketId() { return ticketId; }
    public void setTicketId(long ticketId) { this.ticketId = ticketId; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
