package com.ycinma.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// One booking with its joined details (customer, movie, seat, snacks)
public class BookingRow {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm");

    private long bookingId;
    private long customerId;
    private String customerName;
    private long ticketId;
    private String movieTitle;
    private long hallId;
    private String seatLabel;
    private String snacks;
    private double totalPrice;
    private LocalDateTime time;
    private boolean active;
    private String clerkName;

    public BookingRow(long bookingId, long customerId, String customerName, long ticketId, String movieTitle,
                      long hallId, String seatLabel, String snacks, double totalPrice, LocalDateTime time,
                      boolean active, String clerkName) {
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.ticketId = ticketId;
        this.movieTitle = movieTitle;
        this.hallId = hallId;
        this.seatLabel = seatLabel;
        this.snacks = snacks;
        this.totalPrice = totalPrice;
        this.time = time;
        this.active = active;
        this.clerkName = clerkName;
    }

    public long getBookingId() { return bookingId; }
    public long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public long getTicketId() { return ticketId; }
    public String getMovieTitle() { return movieTitle == null ? "-" : movieTitle; }
    public long getHallId() { return hallId; }
    public String getHallName() { return hallId == 0 ? "-" : "Hall " + hallId; }
    public String getSeatLabel() { return seatLabel == null ? "-" : seatLabel; }
    public String getSnacks() { return snacks == null || snacks.isEmpty() ? "-" : snacks; }
    public double getTotalPrice() { return totalPrice; }
    public LocalDateTime getTime() { return time; }
    public String getTimeText() { return time == null ? "-" : time.format(FMT); }
    public boolean isActive() { return active; }
    public String getStatus() { return active ? "Active" : "Cancelled"; }
    public String getClerkName() { return clerkName == null ? "-" : clerkName; }
}
