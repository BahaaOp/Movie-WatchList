package com.example.moviewatchlist;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

public class MovieListActivity extends AppCompatActivity {

    ImageButton btnBack;

    RecyclerView rvMovies;
    MovieAdapter movieAdapter;

    TextView tvNoMovies;
    EditText etSearch;

    Spinner spFilterStatus;
    Spinner spFilterGenre;

    View filterLayout;
    View libraryHeader;
    View libraryDivider;

    // All movies saved in SQLite
    List<Movie> movies = new ArrayList<>();

    // Handler for delaying online searches
    private final Handler searchHandler =
            new Handler(Looper.getMainLooper());

    private Runnable searchRunnable;

    // Prevent outdated search results
    private int searchRequestId = 0;

    // Determine whether the screen is opened in search mode
    private boolean searchMode;

    private static final String ALL_STATUSES = "All Statuses";
    private static final String ALL_GENRES = "All Genres";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_list);

        // Read the mode passed by MenuActivity
        searchMode = getIntent().getBooleanExtra(
                "searchMode", false);

        // Connect Java variables to XML components
        btnBack = findViewById(R.id.btnBack);
        rvMovies = findViewById(R.id.rvMovies);
        tvNoMovies = findViewById(R.id.tvNoMovies);
        etSearch = findViewById(R.id.etSearch);

        spFilterStatus = findViewById(R.id.spFilterStatus);
        spFilterGenre = findViewById(R.id.spFilterGenre);

        filterLayout = findViewById(R.id.filterLayout);
        libraryHeader = findViewById(R.id.libraryHeader);
        libraryDivider = findViewById(R.id.libraryDivider);

        // back button please dont modify
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Configure the RecyclerView
        rvMovies.setLayoutManager(
                new LinearLayoutManager(this));

        // Connect movie card actions
        movieAdapter = new MovieAdapter(
                new ArrayList<>(),
                new MovieAdapter.OnMovieClickListener() {

                    // Open movie details
                    @Override
                    public void onMovieClick(Movie movie) {

                        Intent intent =
                                MovieDetailsActivity.createIntent(
                                        MovieListActivity.this,
                                        movie);

                        startActivity(intent);
                    }

                    // Open the Edit Movie screen
                    @Override
                    public void onEditClick(Movie movie) {

                        if (!movie.isOnlineResult()) {

                            Intent intent =
                                    RegistrationActivity.createEditIntent(
                                            MovieListActivity.this,
                                            movie);

                            startActivity(intent);
                        }
                    }

                    // Confirm movie deletion
                    @Override
                    public void onDeleteClick(Movie movie) {

                        if (!movie.isOnlineResult()) {

                            confirmDelete(movie);
                        }
                    }
                });

        rvMovies.setAdapter(movieAdapter);

        // Configure search behavior
        setupSearch();

        if (searchMode) {

            // SEARCH BUTTON: Online TMDB search
            setTitle("Discover Movies");

            etSearch.setHint("Search movies online...");

            showDiscoveryHome();

            // Automatically open the keyboard
            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_VISIBLE);

            etSearch.requestFocus();

        } else {

            // VIEW MOVIES BUTTON: Saved watchlist
            setTitle("Your Watchlist");

            etSearch.setHint("Search your watchlist...");

            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams
                            .SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams
                            .SOFT_INPUT_STATE_ALWAYS_HIDDEN);

            loadSavedMovies();

            setupFilters();

            showWatchlist();
        }
    }

    // ==========================================
    // CONFIGURE WATCH STATUS AND GENRE FILTERS
    // ==========================================

    private void setupFilters() {

        List<String> statuses = new ArrayList<>();

        statuses.add(ALL_STATUSES);
        statuses.add("Want to Watch");
        statuses.add("Watching");
        statuses.add("Watched");

        // Connect status options to the spinner
        spFilterStatus.setAdapter(
                createSpinnerAdapter(statuses));

        // Generate genre options
        refreshGenreOptions();

        // Listen for changes in either filter
        AdapterView.OnItemSelectedListener filterListener =
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        // Filters apply only to saved movies
                        if (!searchMode) {

                            applyFilters();
                        }
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                };

        spFilterStatus.setOnItemSelectedListener(
                filterListener);

        spFilterGenre.setOnItemSelectedListener(
                filterListener);
    }

    // ==========================================
    // CREATE DARK THEME SPINNER ADAPTER
    // ==========================================

    private ArrayAdapter<String> createSpinnerAdapter(
            List<String> options) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        options) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView textView =
                                (TextView) super.getView(
                                        position,
                                        convertView,
                                        parent);

                        textView.setTextColor(Color.WHITE);
                        textView.setTextSize(13);

                        return textView;
                    }

                    @Override
                    public View getDropDownView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView textView =
                                (TextView) super.getDropDownView(
                                        position,
                                        convertView,
                                        parent);

                        textView.setTextColor(Color.WHITE);

                        textView.setBackgroundColor(
                                Color.parseColor("#242428"));

                        textView.setTextSize(14);

                        return textView;
                    }
                };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        return adapter;
    }

    // ==========================================
    // GENERATE GENRE FILTER OPTIONS
    // ==========================================

    private void refreshGenreOptions() {

        String previousGenre = ALL_GENRES;

        // Preserve the previously selected genre
        if (spFilterGenre.getSelectedItem() != null) {

            previousGenre =
                    spFilterGenre.getSelectedItem().toString();
        }

        // Prevent duplicate genres and sort alphabetically
        TreeSet<String> uniqueGenres =
                new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        // Retrieve genres from saved movies
        for (Movie movie : movies) {

            String genre = movie.getGenre();

            if (genre != null && !genre.trim().isEmpty()) {

                uniqueGenres.add(genre.trim());
            }
        }

        List<String> genres = new ArrayList<>();

        genres.add(ALL_GENRES);
        genres.addAll(uniqueGenres);

        spFilterGenre.setAdapter(
                createSpinnerAdapter(genres));

        // Restore the previously selected genre
        int selectedPosition = 0;

        for (int i = 0; i < genres.size(); i++) {

            if (genres.get(i)
                    .equalsIgnoreCase(previousGenre)) {

                selectedPosition = i;
                break;
            }
        }

        spFilterGenre.setSelection(selectedPosition);
    }

    // ==========================================
    // APPLY LOCAL SEARCH AND FILTERS
    // ==========================================

    private void applyFilters() {

        // Never apply local filters to online results
        if (searchMode) {
            return;
        }

        String query = etSearch.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String selectedStatus =
                spFilterStatus.getSelectedItem() != null
                        ? spFilterStatus.getSelectedItem().toString()
                        : ALL_STATUSES;

        String selectedGenre =
                spFilterGenre.getSelectedItem() != null
                        ? spFilterGenre.getSelectedItem().toString()
                        : ALL_GENRES;

        List<Movie> filteredMovies = new ArrayList<>();

        // Check every saved movie
        for (Movie movie : movies) {

            boolean matchesStatus =
                    ALL_STATUSES.equals(selectedStatus)
                            || selectedStatus.equalsIgnoreCase(
                            movie.getStatus());

            boolean matchesGenre =
                    ALL_GENRES.equals(selectedGenre)
                            || selectedGenre.equalsIgnoreCase(
                            movie.getGenre());

            // Search locally by movie title
            boolean matchesTitle =
                    query.isEmpty()
                            || (movie.getTitle() != null
                            && movie.getTitle()
                            .toLowerCase(Locale.ROOT)
                            .contains(query));

            // Movie must match all three conditions
            if (matchesStatus
                    && matchesGenre
                    && matchesTitle) {

                filteredMovies.add(movie);
            }
        }

        // Display matching movies
        if (filteredMovies.isEmpty()) {

            if (movies.isEmpty()) {

                showMessage(
                        "No movies in your watchlist.");

            } else {

                showMessage(
                        "No saved movies match your search or filters.");
            }

        } else {

            movieAdapter.setMovies(filteredMovies);

            tvNoMovies.setVisibility(View.GONE);

            rvMovies.setVisibility(View.VISIBLE);

            rvMovies.scrollToPosition(0);
        }
    }

    // ==========================================
    // CONFIRM MOVIE DELETION
    // ==========================================

    private void confirmDelete(Movie movie) {

        new AlertDialog.Builder(this)

                .setTitle("Delete Movie?")

                .setMessage(
                        "Are you sure you want to remove "
                                + movie.getTitle()
                                + " from your watchlist?")

                .setNegativeButton("Cancel", null)

                .setPositiveButton("Delete",
                        (dialog, which) -> deleteMovie(movie))

                .show();
    }

    // ==========================================
    // DELETE MOVIE FROM SQLITE
    // ==========================================

    private void deleteMovie(Movie movie) {

        MovieDatabaseHelper database =
                new MovieDatabaseHelper(this);

        try {

            boolean deleted =
                    database.deleteMovie(movie.getId());

            if (deleted) {

                Toast.makeText(
                        this,
                        "Movie deleted successfully!",
                        Toast.LENGTH_SHORT
                ).show();

            } else {

                Toast.makeText(
                        this,
                        "Movie not found.",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to delete movie.",
                    Toast.LENGTH_SHORT
            ).show();

        } finally {

            database.close();
        }

        // Refresh the watchlist after deletion
        loadSavedMovies();

        refreshGenreOptions();

        showWatchlist();
    }

    // ==========================================
    // LOAD SAVED MOVIES FROM SQLITE
    // ==========================================

    private void loadSavedMovies() {

        MovieDatabaseHelper database =
                new MovieDatabaseHelper(this);

        try {

            List<Movie> savedMovies =
                    database.getAllMovies();

            movies.clear();

            movies.addAll(savedMovies);

        } finally {

            database.close();
        }
    }

    // ==========================================
    // REFRESH THE SCREEN AUTOMATICALLY
    // ==========================================

    @Override
    protected void onResume() {

        super.onResume();

        if (searchMode) {

            // Remain in online search mode
            if (etSearch.getText().toString()
                    .trim().isEmpty()) {

                showDiscoveryHome();
            }

            return;
        }

        // Refresh saved movies after adding or editing
        loadSavedMovies();

        refreshGenreOptions();

        showWatchlist();
    }

    // ==========================================
    // MONITOR THE SEARCH BAR
    // ==========================================

    private void setupSearch() {

        etSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                String query = s.toString().trim();

                // VIEW MOVIES: Search saved movies only
                if (!searchMode) {

                    applyFilters();

                    return;
                }

                // SEARCH: Search TMDB online

                // Invalidate previous requests
                final int requestId = ++searchRequestId;

                // Cancel pending searches
                if (searchRunnable != null) {

                    searchHandler.removeCallbacks(
                            searchRunnable);
                }

                // Show the discovery screen when cleared
                if (query.isEmpty()) {

                    showDiscoveryHome();

                    return;
                }

                // Hide watchlist filters
                filterLayout.setVisibility(View.GONE);

                libraryHeader.setVisibility(View.GONE);

                libraryDivider.setVisibility(View.GONE);

                // Require at least two characters
                if (query.length() < 2) {

                    showMessage(
                            "Enter at least 2 characters.");

                    return;
                }

                showMessage("Searching movies...");

                // Wait 500 milliseconds before searching
                searchRunnable = () ->
                        searchOnlineMovies(query, requestId);

                searchHandler.postDelayed(
                        searchRunnable, 500);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // ==========================================
    // SEARCH TMDB ONLINE
    // ==========================================

    private void searchOnlineMovies(
            String query, int requestId) {

        TMDBHelper.searchMovies(
                query, new TMDBHelper.SearchCallback() {

                    @Override
                    public void onResult(List<Movie> results) {

                        // Ignore outdated search results
                        if (requestId != searchRequestId
                                || isFinishing()
                                || isDestroyed()) {

                            return;
                        }

                        if (results.isEmpty()) {

                            showMessage("No movies found.");

                            return;
                        }

                        // Display online movies
                        movieAdapter.setMovies(results);

                        tvNoMovies.setVisibility(View.GONE);

                        rvMovies.setVisibility(View.VISIBLE);

                        rvMovies.scrollToPosition(0);
                    }

                    @Override
                    public void onError(String message) {

                        // Ignore outdated search errors
                        if (requestId != searchRequestId
                                || isFinishing()
                                || isDestroyed()) {

                            return;
                        }

                        showMessage(message);
                    }
                });
    }

    // ==========================================
    // DISPLAY THE PERSONAL WATCHLIST
    // ==========================================

    private void showWatchlist() {

        if (searchMode) {
            return;
        }

        filterLayout.setVisibility(View.VISIBLE);

        libraryHeader.setVisibility(View.VISIBLE);

        libraryDivider.setVisibility(View.VISIBLE);

        // Display saved movies using local filters
        applyFilters();
    }

    // ==========================================
    // DISPLAY THE ONLINE SEARCH SCREEN
    // ==========================================

    private void showDiscoveryHome() {

        // Hide saved watchlist components
        filterLayout.setVisibility(View.GONE);

        libraryHeader.setVisibility(View.GONE);

        libraryDivider.setVisibility(View.GONE);

        // Display the online search instructions
        showMessage(
                "Search for a movie to discover online.");
    }

    // ==========================================
    // DISPLAY LOADING OR ERROR MESSAGES
    // ==========================================

    private void showMessage(String message) {

        movieAdapter.setMovies(new ArrayList<>());

        // Preserve the layout space
        rvMovies.setVisibility(View.INVISIBLE);

        tvNoMovies.setText(message);

        tvNoMovies.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // CLEAN UP WHEN THE SCREEN IS CLOSED
    // ==========================================

    @Override
    protected void onDestroy() {

        searchRequestId++;

        searchHandler.removeCallbacksAndMessages(null);

        super.onDestroy();
    }
}