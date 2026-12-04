package com.example.moviewatchlist;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

public class MovieDetailsActivity extends AppCompatActivity {

    ImageButton btnBack;
    ImageView imgDetailsPoster;

    TextView tvDetailsTitle;
    TextView tvDetailsGenre;
    TextView tvDetailsYear;
    TextView tvDetailsStatus;
    TextView tvDetailsPlatforms;

    RatingBar rbDetailsRating;

    Button btnEditMovie;
    Button btnDeleteMovie;

    MovieDatabaseHelper database;

    private Movie currentMovie;

    private boolean onlineResult;

    private int movieId;

    // Prepare movie information for this activity
    public static Intent createIntent(Context context, Movie movie) {

        Intent intent = new Intent(
                context, MovieDetailsActivity.class);

        intent.putExtra("id", movie.getId());
        intent.putExtra("title", movie.getTitle());
        intent.putExtra("genre", movie.getGenre());
        intent.putExtra("year", movie.getYear());
        intent.putExtra("status", movie.getStatus());
        intent.putExtra("platforms", movie.getPlatforms());
        intent.putExtra("rating", movie.getRating());
        intent.putExtra("posterUrl", movie.getPosterUrl());
        intent.putExtra("onlineResult", movie.isOnlineResult());

        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_details);

        // Connect Java variables to XML components
        btnBack = findViewById(R.id.btnBack);

        imgDetailsPoster = findViewById(R.id.imgDetailsPoster);

        tvDetailsTitle = findViewById(R.id.tvDetailsTitle);
        tvDetailsGenre = findViewById(R.id.tvDetailsGenre);
        tvDetailsYear = findViewById(R.id.tvDetailsYear);
        tvDetailsStatus = findViewById(R.id.tvDetailsStatus);
        tvDetailsPlatforms = findViewById(R.id.tvDetailsPlatforms);

        rbDetailsRating = findViewById(R.id.rbDetailsRating);

        btnEditMovie = findViewById(R.id.btnEditMovie);
        btnDeleteMovie = findViewById(R.id.btnDeleteMovie);

        // Connect to SQLite
        database = new MovieDatabaseHelper(this);

        // back button please dont modify
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Retrieve information from the selected movie
        Intent intent = getIntent();

        movieId = intent.getIntExtra("id", -1);

        onlineResult = intent.getBooleanExtra(
                "onlineResult", false);

        currentMovie = new Movie(
                movieId,
                intent.getStringExtra("title"),
                intent.getStringExtra("genre"),
                intent.getIntExtra("year", 0),
                intent.getStringExtra("status"),
                intent.getStringExtra("platforms"),
                intent.getIntExtra("rating", 0)
        );

        currentMovie.setPosterUrl(
                intent.getStringExtra("posterUrl"));

        currentMovie.setOnlineResult(onlineResult);

        // Configure the action buttons
        setupButtons();
    }

    // ==========================================
    // REFRESH MOVIE DETAILS
    // ==========================================

    @Override
    protected void onResume() {

        super.onResume();

        // Retrieve updated information for saved movies
        if (!onlineResult) {

            currentMovie = database.getMovieById(movieId);

            if (currentMovie == null) {

                Toast.makeText(
                        this,
                        "Movie not found.",
                        Toast.LENGTH_SHORT
                ).show();

                finish();
                return;
            }
        }

        // Refresh the screen after editing a movie
        displayMovie();
    }

    // ==========================================
    // DISPLAY MOVIE INFORMATION
    // ==========================================

    private void displayMovie() {

        tvDetailsTitle.setText(
                currentMovie.getTitle() != null
                        ? currentMovie.getTitle()
                        : "Unknown Movie");

        tvDetailsGenre.setText(
                currentMovie.getGenre() != null
                        ? currentMovie.getGenre()
                        : "Unknown Genre");

        tvDetailsYear.setText(
                currentMovie.getYear() > 0
                        ? String.valueOf(currentMovie.getYear())
                        : "Unknown Year");

        // Display the watch status
        String status = onlineResult
                ? "Online Result"
                : currentMovie.getStatus();

        tvDetailsStatus.setText(status);

        applyStatusStyle(status);

        // Display streaming platforms
        String platforms = currentMovie.getPlatforms();

        if (platforms != null && !platforms.trim().isEmpty()) {

            tvDetailsPlatforms.setText(platforms);

        } else {

            tvDetailsPlatforms.setText(
                    "No platforms selected");
        }

        // Display the personal movie rating
        rbDetailsRating.setRating(
                onlineResult ? 0 : currentMovie.getRating());

        // Display the movie poster
        displayPoster();
    }

    // ==========================================
    // CONFIGURE ACTION BUTTONS
    // ==========================================

    private void setupButtons() {

        btnEditMovie.setEnabled(true);

        if (onlineResult) {

            // Online movies can be added to the watchlist
            btnEditMovie.setText("Add to Watchlist");

            btnEditMovie
                    .setCompoundDrawablesRelativeWithIntrinsicBounds(
                            R.drawable.ic_mw_add, 0, 0, 0);

            // Unsaved movies cannot be deleted
            btnDeleteMovie.setVisibility(View.GONE);

            btnEditMovie.setOnClickListener(
                    v -> addToWatchlist());

        } else {

            // Saved movies can be edited
            btnEditMovie.setText("Edit Movie");

            btnEditMovie
                    .setCompoundDrawablesRelativeWithIntrinsicBounds(
                            R.drawable.ic_mw_edit, 0, 0, 0);

            btnEditMovie.setOnClickListener(v -> {

                Intent intent =
                        RegistrationActivity.createEditIntent(
                                MovieDetailsActivity.this,
                                currentMovie);

                startActivity(intent);
            });

            // Saved movies can also be deleted
            btnDeleteMovie.setVisibility(View.VISIBLE);
            btnDeleteMovie.setEnabled(true);

            btnDeleteMovie.setOnClickListener(
                    v -> confirmDelete());
        }
    }

    // ==========================================
    // ADD AN ONLINE MOVIE TO THE WATCHLIST
    // ==========================================

    private void addToWatchlist() {

        btnEditMovie.setEnabled(false);

        try {

            long result = database.insertMovie(currentMovie);

            if (result != -1) {

                Toast.makeText(
                        this,
                        "Movie added to your watchlist!",
                        Toast.LENGTH_SHORT
                ).show();

                btnEditMovie.setText("Added to Watchlist");

                finish();

            } else {

                Toast.makeText(
                        this,
                        "Movie already exists or could not be saved.",
                        Toast.LENGTH_SHORT
                ).show();

                btnEditMovie.setEnabled(true);
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to save movie.",
                    Toast.LENGTH_SHORT
            ).show();

            btnEditMovie.setEnabled(true);
        }
    }

    // ==========================================
    // CONFIRM MOVIE DELETION
    // ==========================================

    private void confirmDelete() {

        new AlertDialog.Builder(this)

                .setTitle("Delete Movie?")

                .setMessage(
                        "Are you sure you want to remove "
                                + currentMovie.getTitle()
                                + " from your watchlist?")

                .setNegativeButton("Cancel", null)

                .setPositiveButton("Delete",
                        (dialog, which) -> deleteMovie())

                .show();
    }

    // ==========================================
    // DELETE A SAVED MOVIE
    // ==========================================

    private void deleteMovie() {

        try {

            boolean deleted =
                    database.deleteMovie(currentMovie.getId());

            if (deleted) {

                Toast.makeText(
                        this,
                        "Movie deleted successfully!",
                        Toast.LENGTH_SHORT
                ).show();

                finish();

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
        }
    }

    // ==========================================
    // DISPLAY THE MOVIE POSTER
    // ==========================================

    private void displayPoster() {

        // Clear the previous poster
        Glide.with(this).clear(imgDetailsPoster);

        imgDetailsPoster.setImageResource(
                R.drawable.ic_mw_logo);

        Movie selectedMovie = currentMovie;

        String posterUrl = selectedMovie.getPosterUrl();

        if (posterUrl != null && !posterUrl.isEmpty()) {

            loadPoster(posterUrl);

        } else if (selectedMovie.getTitle() != null
                && !selectedMovie.getTitle().trim().isEmpty()) {

            TMDBHelper.getMoviePoster(
                    selectedMovie.getTitle(),
                    String.valueOf(selectedMovie.getYear()),
                    result -> {

                        if (isFinishing() || isDestroyed()
                                || currentMovie != selectedMovie) {

                            return;
                        }

                        if (result != null && !result.isEmpty()) {

                            selectedMovie.setPosterUrl(result);

                            loadPoster(result);
                        }
                    });
        }
    }

    // Load a poster using Glide
    private void loadPoster(String posterUrl) {

        Glide.with(this)
                .load(posterUrl)
                .centerCrop()
                .placeholder(R.drawable.ic_mw_logo)
                .error(R.drawable.ic_mw_logo)
                .into(imgDetailsPoster);
    }

    // ==========================================
    // APPLY WATCH STATUS COLORS
    // ==========================================

    private void applyStatusStyle(String status) {

        GradientDrawable background = new GradientDrawable();

        float density = getResources()
                .getDisplayMetrics().density;

        background.setCornerRadius(12 * density);

        if ("Watched".equalsIgnoreCase(status)) {

            background.setColor(Color.parseColor("#06472C"));

            tvDetailsStatus.setTextColor(
                    Color.parseColor("#5CF59A"));

        } else if ("Watching".equalsIgnoreCase(status)) {

            background.setColor(Color.parseColor("#422D08"));

            tvDetailsStatus.setTextColor(
                    Color.parseColor("#FFD166"));

        } else if ("Online Result".equalsIgnoreCase(status)) {

            background.setColor(Color.parseColor("#172554"));

            tvDetailsStatus.setTextColor(
                    Color.parseColor("#93C5FD"));

        } else {

            background.setColor(Color.parseColor("#450A0A"));

            tvDetailsStatus.setTextColor(
                    Color.parseColor("#FCA5A5"));
        }

        tvDetailsStatus.setBackground(background);
    }

    // ==========================================
    // CLOSE THE DATABASE CONNECTION
    // ==========================================

    @Override
    protected void onDestroy() {

        if (database != null) {

            database.close();
        }

        super.onDestroy();
    }
}