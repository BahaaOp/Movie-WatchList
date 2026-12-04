package com.example.moviewatchlist;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class MovieDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "MovieWatchlist.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_MOVIES = "movies";

    // Constructor
    public MovieDatabaseHelper(Context context) {

        super(context.getApplicationContext(),
                DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Create the database table
    @Override
    public void onCreate(SQLiteDatabase db) {

        String createTable = "CREATE TABLE " + TABLE_MOVIES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "tmdb_id INTEGER UNIQUE, "
                + "title TEXT NOT NULL COLLATE NOCASE, "
                + "genre TEXT, "
                + "year INTEGER NOT NULL, "
                + "status TEXT NOT NULL, "
                + "platforms TEXT, "
                + "rating INTEGER DEFAULT 0, "
                + "poster_url TEXT, "
                + "UNIQUE(title, year)"
                + ")";

        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        throw new IllegalStateException(
                "Database migration is not implemented.");
    }

    // ==========================================
    // ADD A MOVIE
    // ==========================================

    public long insertMovie(Movie movie) {

        int tmdbId = movie.isOnlineResult()
                ? movie.getId() : 0;

        return insertMovie(movie, tmdbId);
    }

    // ==========================================
    // ADD A MOVIE WITH AN OPTIONAL TMDB ID
    // ==========================================

    public long insertMovie(Movie movie, int tmdbId) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = createMovieValues(movie);

        // Preserve the original TMDB movie ID
        if (tmdbId > 0) {

            values.put("tmdb_id", tmdbId);
        }

        // Prevent duplicate movies
        return db.insertWithOnConflict(
                TABLE_MOVIES,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE);
    }

    // ==========================================
    // RETRIEVE ALL SAVED MOVIES
    // ==========================================

    public List<Movie> getAllMovies() {

        List<Movie> movies = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_MOVIES,
                null,
                null,
                null,
                null,
                null,
                "id DESC")) {

            while (cursor.moveToNext()) {

                movies.add(readMovie(cursor));
            }
        }

        return movies;
    }

    // ==========================================
    // RETRIEVE ONE SAVED MOVIE
    // ==========================================

    public Movie getMovieById(int id) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_MOVIES,
                null,
                "id = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null)) {

            if (cursor.moveToFirst()) {

                return readMovie(cursor);
            }
        }

        return null;
    }

    // ==========================================
    // UPDATE A SAVED MOVIE
    // ==========================================

    public boolean updateMovie(Movie movie) {

        if (movie.isOnlineResult()) {
            return false;
        }

        Movie existingMovie = getMovieById(movie.getId());

        if (existingMovie == null) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = createMovieValues(movie);

        // Check whether the movie title or year has changed
        boolean identityChanged =
                !existingMovie.getTitle().equalsIgnoreCase(
                        movie.getTitle().trim())
                        || existingMovie.getYear() != movie.getYear();

        // Remove outdated poster and TMDB information
        if (identityChanged) {

            values.putNull("poster_url");
            values.putNull("tmdb_id");
        }

        int rowsUpdated = db.updateWithOnConflict(
                TABLE_MOVIES,
                values,
                "id = ?",
                new String[]{String.valueOf(movie.getId())},
                SQLiteDatabase.CONFLICT_IGNORE);

        return rowsUpdated > 0;
    }

    // ==========================================
    // DELETE A MOVIE
    // ==========================================

    public boolean deleteMovie(int id) {

        SQLiteDatabase db = getWritableDatabase();

        int rowsDeleted = db.delete(
                TABLE_MOVIES,
                "id = ?",
                new String[]{String.valueOf(id)});

        return rowsDeleted > 0;
    }

    // ==========================================
    // PREPARE MOVIE INFORMATION FOR SQLITE
    // ==========================================

    private ContentValues createMovieValues(Movie movie) {

        if (movie.getTitle() == null
                || movie.getTitle().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Movie title cannot be empty.");
        }

        ContentValues values = new ContentValues();

        values.put("title", movie.getTitle().trim());
        values.put("genre", movie.getGenre());
        values.put("year", movie.getYear());

        String status = movie.getStatus();

        // Direct online additions default to Want to Watch
        if (movie.isOnlineResult()
                || (!"Watched".equals(status)
                && !"Watching".equals(status)
                && !"Want to Watch".equals(status))) {

            status = "Want to Watch";
        }

        values.put("status", status);
        values.put("platforms", movie.getPlatforms());

        // Ratings are only available for watched movies
        int rating = 0;

        if ("Watched".equals(status)) {

            rating = Math.max(0,
                    Math.min(5, movie.getRating()));
        }

        values.put("rating", rating);
        values.put("poster_url", movie.getPosterUrl());

        return values;
    }

    // ==========================================
    // CONVERT SQLITE RECORD INTO A MOVIE OBJECT
    // ==========================================

    private Movie readMovie(Cursor cursor) {

        Movie movie = new Movie(

                cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")),

                cursor.getString(
                        cursor.getColumnIndexOrThrow("title")),

                cursor.getString(
                        cursor.getColumnIndexOrThrow("genre")),

                cursor.getInt(
                        cursor.getColumnIndexOrThrow("year")),

                cursor.getString(
                        cursor.getColumnIndexOrThrow("status")),

                cursor.getString(
                        cursor.getColumnIndexOrThrow("platforms")),

                cursor.getInt(
                        cursor.getColumnIndexOrThrow("rating"))
        );

        movie.setPosterUrl(
                cursor.getString(
                        cursor.getColumnIndexOrThrow("poster_url")));

        movie.setOnlineResult(false);

        return movie;
    }
}