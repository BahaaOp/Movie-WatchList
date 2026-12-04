package com.example.moviewatchlist;

public class Movie {

    // Movie information
    private int id;
    private String title;
    private String genre;
    private int year;
    private String status;
    private String platforms;
    private int rating;

    // TMDB online search information
    private String posterUrl;
    private boolean onlineResult;

    // Empty constructor
    public Movie() { }

    // Main constructor
    public Movie(int id, String title, String genre, int year,
                 String status, String platforms, int rating) {

        this.id = id;
        this.title = title;
        this.genre = genre;
        this.year = year;
        this.status = status;
        this.platforms = platforms;
        this.rating = rating;
    }

    // Getters and setters

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getGenre() { return genre; }

    public void setGenre(String genre) { this.genre = genre; }

    public int getYear() { return year; }

    public void setYear(int year) { this.year = year; }

    public String getStatus() { return status; }

    public void setStatus(String status) { this.status = status; }

    public String getPlatforms() { return platforms; }

    public void setPlatforms(String platforms) {
        this.platforms = platforms;
    }

    public int getRating() { return rating; }

    public void setRating(int rating) { this.rating = rating; }

    // Get the movie poster directly from TMDB
    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String posterUrl) {
        this.posterUrl = posterUrl;
    }

    // Check whether the movie is an online search result
    public boolean isOnlineResult() {
        return onlineResult;
    }

    public void setOnlineResult(boolean onlineResult) {
        this.onlineResult = onlineResult;
    }
}