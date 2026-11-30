package com.example.moviewatchlist;

public class Movie {
    private int id;
    private String title;
    private String genre;
    private int year;
    private String status;      // "Want to Watch", "Watching" or "Watched"
    private String platforms;   // e.g. "Netflix,Shahid,etc"
    private int rating;         // 0 = not rated, 1-5 when Watched

    public Movie() { }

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
    public void setPlatforms(String platforms) { this.platforms = platforms; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
}