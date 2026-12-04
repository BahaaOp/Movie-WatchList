package com.example.moviewatchlist;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TMDBHelper {

    // Retrieve the existing API key
    private static final String API_KEY =
            BuildConfig.TMDB_API_KEY;

    // TMDB API and image addresses
    private static final String SEARCH_URL =
            "https://api.themoviedb.org/3/search/movie";

    private static final String IMAGE_URL =
            "https://image.tmdb.org/t/p/w500";

    // Execute internet requests in the background
    private static final ExecutorService executor =
            Executors.newFixedThreadPool(2);

    // Return results to the main application thread
    private static final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    // Callback for retrieving one poster
    public interface PosterCallback {
        void onResult(String posterUrl);
    }

    // Callback for retrieving multiple movies
    public interface SearchCallback {

        void onResult(List<Movie> movies);

        void onError(String message);
    }

    // ==========================================
    // RETRIEVE A SINGLE MOVIE POSTER
    // ==========================================

    public static void getMoviePoster(
            String title, String year,
            PosterCallback callback) {

        executor.execute(() -> {

            String posterUrl = null;

            try {

                if (title != null && !title.trim().isEmpty()) {

                    JSONArray results = requestMovies(title, year);

                    for (int i = 0; i < results.length(); i++) {

                        JSONObject item = results.getJSONObject(i);

                        String movieTitle =
                                item.optString("title", "");

                        String originalTitle =
                                item.optString("original_title", "");

                        String releaseDate =
                                item.optString("release_date", "");

                        boolean titleMatches =
                                movieTitle.equalsIgnoreCase(title.trim())
                                        || originalTitle.equalsIgnoreCase(title.trim());

                        boolean yearMatches =
                                year == null
                                        || !year.matches("[0-9]{4}")
                                        || releaseDate.startsWith(year);

                        if (titleMatches && yearMatches) {

                            posterUrl = extractPosterUrl(item);

                            if (posterUrl != null) {
                                break;
                            }
                        }
                    }
                }

            } catch (Exception e) {

                Log.e("TMDB", "Poster request failed: "
                        + e.getClass().getSimpleName());
            }

            String finalPosterUrl = posterUrl;

            mainHandler.post(() ->
                    callback.onResult(finalPosterUrl));
        });
    }

    // ==========================================
    // SEARCH FOR MULTIPLE MOVIES ONLINE
    // ==========================================

    public static void searchMovies(
            String query, SearchCallback callback) {

        executor.execute(() -> {

            List<Movie> movies = new ArrayList<>();

            try {

                // Do not search for an empty query
                if (query == null || query.trim().isEmpty()) {

                    mainHandler.post(() ->
                            callback.onResult(movies));

                    return;
                }

                // Retrieve matching movies from TMDB
                JSONArray results = requestMovies(query, null);

                // Convert every search result into a Movie object
                for (int i = 0; i < results.length(); i++) {

                    JSONObject item = results.getJSONObject(i);

                    int id = item.optInt("id", 0);

                    String title =
                            item.optString("title", "Unknown title");

                    String releaseDate =
                            item.optString("release_date", "");

                    int year = 0;

                    // Extract the year from the release date
                    if (releaseDate.length() >= 4) {

                        try {
                            year = Integer.parseInt(
                                    releaseDate.substring(0, 4));

                        } catch (NumberFormatException ignored) {
                            year = 0;
                        }
                    }

                    // Retrieve the movie genre
                    JSONArray genreIds =
                            item.optJSONArray("genre_ids");

                    String genre = "Unknown";

                    if (genreIds != null && genreIds.length() > 0) {

                        genre = getGenreName(
                                genreIds.optInt(0));
                    }

                    // Create a movie from the online result
                    Movie movie = new Movie(
                            id,
                            title,
                            genre,
                            year,
                            "Online Result",
                            "",
                            0
                    );

                    // Store the poster URL directly
                    movie.setPosterUrl(extractPosterUrl(item));

                    // Mark this movie as an online search result
                    movie.setOnlineResult(true);

                    movies.add(movie);
                }

                // Return the movie list to the application
                mainHandler.post(() ->
                        callback.onResult(movies));

            } catch (Exception e) {

                Log.e("TMDB", "Movie search failed: "
                        + e.getClass().getSimpleName());

                mainHandler.post(() ->
                        callback.onError(
                                "Unable to search movies. Please try again."));
            }
        });
    }

    // ==========================================
    // SEND THE INTERNET REQUEST
    // ==========================================

    private static JSONArray requestMovies(
            String query, String year) throws Exception {

        if (API_KEY == null || API_KEY.trim().isEmpty()) {

            throw new IOException("TMDB API key is missing");
        }

        Uri.Builder builder = Uri.parse(SEARCH_URL)
                .buildUpon()
                .appendQueryParameter("api_key", API_KEY)
                .appendQueryParameter("query", query.trim())
                .appendQueryParameter("include_adult", "false")
                .appendQueryParameter("language", "en-US")
                .appendQueryParameter("page", "1");

        // Apply the release year only when provided
        if (year != null && year.matches("[0-9]{4}")) {

            builder.appendQueryParameter(
                    "primary_release_year", year);
        }

        URL url = new URL(builder.build().toString());

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty(
                    "Accept", "application/json");

            // Check whether the request succeeded
            int responseCode = connection.getResponseCode();

            if (responseCode != 200) {

                throw new IOException(
                        "TMDB HTTP error: " + responseCode);
            }

            StringBuilder response = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream(), "UTF-8"))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            // Convert the response into JSON
            JSONObject json =
                    new JSONObject(response.toString());

            return json.getJSONArray("results");

        } finally {

            connection.disconnect();
        }
    }

    // ==========================================
    // CREATE THE COMPLETE POSTER URL
    // ==========================================

    private static String extractPosterUrl(JSONObject movie) {

        if (movie.isNull("poster_path")) {
            return null;
        }

        String posterPath =
                movie.optString("poster_path", "");

        if (!posterPath.startsWith("/")) {
            return null;
        }

        return IMAGE_URL + posterPath;
    }

    // ==========================================
    // CONVERT TMDB GENRE IDs INTO GENRE NAMES
    // ==========================================

    private static String getGenreName(int genreId) {

        switch (genreId) {

            case 28: return "Action";
            case 12: return "Adventure";
            case 16: return "Animation";
            case 35: return "Comedy";
            case 80: return "Crime";
            case 99: return "Documentary";
            case 18: return "Drama";
            case 10751: return "Family";
            case 14: return "Fantasy";
            case 36: return "History";
            case 27: return "Horror";
            case 10402: return "Music";
            case 9648: return "Mystery";
            case 10749: return "Romance";
            case 878: return "Sci-Fi";
            case 10770: return "TV Movie";
            case 53: return "Thriller";
            case 10752: return "War";
            case 37: return "Western";

            default: return "Unknown";
        }
    }
}