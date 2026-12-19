package com.ycinma.model;

// Movie model
public class Movie {
    private long movieId;
    private String category;
    private String director;
    private String title;
    private String description;
    private String scriptAuthor;
    private String language;
    private double duration;
    private long ageRate;
    private String productionCompany;
    private double averageRating;
    private long releaseYear;

    public Movie() {}

    public Movie(long movieId, String category, String director, String title, String description,
                 String scriptAuthor, String language, double duration, long ageRate,
                 String productionCompany, double averageRating, long releaseYear) {
        this.movieId = movieId;
        this.category = category;
        this.director = director;
        this.title = title;
        this.description = description;
        this.scriptAuthor = scriptAuthor;
        this.language = language;
        this.duration = duration;
        this.ageRate = ageRate;
        this.productionCompany = productionCompany;
        this.averageRating = averageRating;
        this.releaseYear = releaseYear;
    }

    public long getMovieId() { return movieId; }
    public void setMovieId(long movieId) { this.movieId = movieId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDirector() { return director; }
    public void setDirector(String director) { this.director = director; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getScriptAuthor() { return scriptAuthor; }
    public void setScriptAuthor(String scriptAuthor) { this.scriptAuthor = scriptAuthor; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public double getDuration() { return duration; }
    public void setDuration(double duration) { this.duration = duration; }
    public long getAgeRate() { return ageRate; }
    public void setAgeRate(long ageRate) { this.ageRate = ageRate; }
    public String getProductionCompany() { return productionCompany; }
    public void setProductionCompany(String productionCompany) { this.productionCompany = productionCompany; }
    public double getAverageRating() { return averageRating; }
    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }
    public long getReleaseYear() { return releaseYear; }
    public void setReleaseYear(long releaseYear) { this.releaseYear = releaseYear; }

    public String getDurationText() {
        int total = (int) Math.round(duration);
        if (total <= 0) return "-";
        return (total / 60) + "h " + (total % 60) + "m";
    }

    public String getAgeBadge() {
        return ageRate <= 0 ? "All" : "+" + ageRate;
    }

    @Override
    public String toString() {
        return title;
    }
}
