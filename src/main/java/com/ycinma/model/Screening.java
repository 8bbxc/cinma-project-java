package com.ycinma.model;

import java.time.LocalTime;

// Screening model
public class Screening {
    private long screeningId;
    private long movieId;
    private String movieTitle;
    private long hallId;
    private double ticketPrice;
    private String screeningType;
    private long screeningResolution;
    private LocalTime startTime;
    private LocalTime endTime;
    private int sold;
    private int hallSeats;

    public Screening() {}

    public Screening(long screeningId, long movieId, String movieTitle, long hallId, double ticketPrice,
                     String screeningType, long screeningResolution, LocalTime startTime, LocalTime endTime,
                     int sold, int hallSeats) {
        this.screeningId = screeningId;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.hallId = hallId;
        this.ticketPrice = ticketPrice;
        this.screeningType = screeningType;
        this.screeningResolution = screeningResolution;
        this.startTime = startTime;
        this.endTime = endTime;
        this.sold = sold;
        this.hallSeats = hallSeats;
    }

    public long getScreeningId() { return screeningId; }
    public long getMovieId() { return movieId; }
    public String getMovieTitle() { return movieTitle; }
    public long getHallId() { return hallId; }
    public double getTicketPrice() { return ticketPrice; }
    public String getScreeningType() { return screeningType; }
    public long getScreeningResolution() { return screeningResolution; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public int getSold() { return sold; }
    public int getHallSeats() { return hallSeats; }

    public String getHallName() { return "Hall " + hallId; }

    public String getOccupancy() {
        int seats = hallSeats <= 0 ? 160 : hallSeats;
        return sold + " / " + seats;
    }

    public double getOccupancyRate() {
        int seats = hallSeats <= 0 ? 160 : hallSeats;
        return sold * 100.0 / seats;
    }

    // Now Showing / Upcoming / Finished based on current time
    public String getStatus() {
        if (startTime == null || endTime == null) return "-";
        LocalTime now = LocalTime.now();
        boolean overnight = endTime.isBefore(startTime);
        boolean running = overnight
                ? (!now.isBefore(startTime) || now.isBefore(endTime))
                : (!now.isBefore(startTime) && now.isBefore(endTime));
        if (running) return "Now Showing";
        if (now.isBefore(startTime)) return "Upcoming";
        return "Finished";
    }

    public String getLabel() {
        return movieTitle + "  |  " + getHallName() + "  |  " + startTime + "  |  " + screeningType;
    }
}
