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

    public Screening() {}

    public Screening(long screeningId, long movieId, String movieTitle, long hallId, double ticketPrice,
                     String screeningType, long screeningResolution, LocalTime startTime, LocalTime endTime) {
        this.screeningId = screeningId;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.hallId = hallId;
        this.ticketPrice = ticketPrice;
        this.screeningType = screeningType;
        this.screeningResolution = screeningResolution;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public long getScreeningId() { return screeningId; }
    public void setScreeningId(long screeningId) { this.screeningId = screeningId; }
    public long getMovieId() { return movieId; }
    public void setMovieId(long movieId) { this.movieId = movieId; }
    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }
    public long getHallId() { return hallId; }
    public void setHallId(long hallId) { this.hallId = hallId; }
    public double getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(double ticketPrice) { this.ticketPrice = ticketPrice; }
    public String getScreeningType() { return screeningType; }
    public void setScreeningType(String screeningType) { this.screeningType = screeningType; }
    public long getScreeningResolution() { return screeningResolution; }
    public void setScreeningResolution(long screeningResolution) { this.screeningResolution = screeningResolution; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
}
