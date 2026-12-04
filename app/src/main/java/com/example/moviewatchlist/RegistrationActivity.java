package com.example.moviewatchlist;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class RegistrationActivity extends AppCompatActivity {

    ImageButton btnBack;

    AutoCompleteTextView etTitle;
    EditText etYear;

    Spinner spGenre;
    RadioGroup rgStatus;

    CheckBox cbNetflix;
    CheckBox cbPrimeVideo;
    CheckBox cbDisneyPlus;
    CheckBox cbHboMax;
    CheckBox cbAppleTvPlus;

    RatingBar rbRating;
    Button btnSave;
    TextView tvRegistrationTitle;

    MovieDatabaseHelper database;

    private boolean editMode = false;
    private int movieId = -1;

    private Movie existingMovie;
    private Movie selectedMovie;

    // Online search variables
    private MovieSuggestionAdapter suggestionAdapter;

    private final Handler searchHandler =
            new Handler(Looper.getMainLooper());

    private Runnable searchRunnable;

    private int searchRequestId = 0;

    private boolean fillingMovie = false;

    // Prepare the activity for editing
    public static Intent createEditIntent(
            Context context, Movie movie) {

        Intent intent = new Intent(
                context, RegistrationActivity.class);

        intent.putExtra("movieId", movie.getId());

        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        // Connect XML components
        btnBack = findViewById(R.id.btnBack);

        etTitle = findViewById(R.id.etTitle);
        etYear = findViewById(R.id.etYear);

        spGenre = findViewById(R.id.spGenre);
        rgStatus = findViewById(R.id.rgStatus);

        cbNetflix = findViewById(R.id.cbNetflix);
        cbPrimeVideo = findViewById(R.id.cbPrimeVideo);
        cbDisneyPlus = findViewById(R.id.cbDisneyPlus);
        cbHboMax = findViewById(R.id.cbHboMax);
        cbAppleTvPlus = findViewById(R.id.cbAppleTvPlus);

        rbRating = findViewById(R.id.rbRating);

        btnSave = findViewById(R.id.btnSave);

        tvRegistrationTitle =
                findViewById(R.id.tvRegistrationTitle);

        // Connect to SQLite
        database = new MovieDatabaseHelper(this);

        // back button please dont modify
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Enable ratings only for watched movies
        rgStatus.setOnCheckedChangeListener(
                (group, checkedId) ->
                        updateRatingAvailability());

        movieId = getIntent().getIntExtra("movieId", -1);

        if (movieId != -1) {

            editMode = true;

            existingMovie = database.getMovieById(movieId);

            if (existingMovie == null) {

                Toast.makeText(
                        this,
                        "Movie not found.",
                        Toast.LENGTH_SHORT
                ).show();

                finish();
                return;
            }

            loadMovieInformation();

        } else {

            tvRegistrationTitle.setText("Add Movie");

            btnSave.setText("Save Movie");

            etTitle.setHint("Search or enter movie title");

            rgStatus.check(R.id.rbWantToWatch);

            // Activate automatic movie suggestions
            setupMovieSearch();
        }

        updateRatingAvailability();

        btnSave.setOnClickListener(v -> saveMovie());
    }

    // ==========================================
    // CONFIGURE LIVE MOVIE SUGGESTIONS
    // ==========================================

    private void setupMovieSearch() {

        suggestionAdapter = new MovieSuggestionAdapter();

        etTitle.setAdapter(suggestionAdapter);

        etTitle.setThreshold(2);

        // Handle selection of an online movie
        etTitle.setOnItemClickListener(
                (parent, view, position, id) -> {

                    Movie movie =
                            (Movie) parent.getItemAtPosition(position);

                    fillMovieInformation(movie);
                });

        // Monitor changes in the movie title
        etTitle.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start,
                    int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count) {

                // Ignore changes caused by selecting a movie
                if (fillingMovie
                        || etTitle.isPerformingCompletion()) {

                    return;
                }

                // Remove the previous online selection
                selectedMovie = null;

                String query = s.toString().trim();

                final int requestId = ++searchRequestId;

                // Cancel the previous pending search
                if (searchRunnable != null) {

                    searchHandler.removeCallbacks(
                            searchRunnable);
                }

                suggestionAdapter.setMovies(
                        new ArrayList<>());

                etTitle.dismissDropDown();

                // Require at least two characters
                if (query.length() < 2) {
                    return;
                }

                // Search after the user stops typing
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
    // SEARCH TMDB FOR MATCHING MOVIES
    // ==========================================

    private void searchOnlineMovies(
            String query, int requestId) {

        TMDBHelper.searchMovies(
                query, new TMDBHelper.SearchCallback() {

                    @Override
                    public void onResult(List<Movie> results) {

                        // Ignore outdated or invalid search results
                        if (requestId != searchRequestId
                                || isFinishing()
                                || isDestroyed()
                                || !etTitle.hasFocus()
                                || !query.equals(
                                etTitle.getText().toString().trim())) {

                            return;
                        }

                        // Limit the dropdown to ten suggestions
                        List<Movie> suggestions = new ArrayList<>();

                        int limit = Math.min(results.size(), 10);

                        for (int i = 0; i < limit; i++) {

                            suggestions.add(results.get(i));
                        }

                        suggestionAdapter.setMovies(suggestions);

                        // Display matching movies
                        if (!suggestions.isEmpty()) {

                            etTitle.setDropDownHeight(
                                    dp(Math.min(
                                            suggestions.size() * 80,
                                            320)));

                            etTitle.showDropDown();

                        } else {

                            etTitle.dismissDropDown();
                        }
                    }

                    @Override
                    public void onError(String message) {

                        if (requestId != searchRequestId
                                || isFinishing()
                                || isDestroyed()
                                || !etTitle.hasFocus()) {

                            return;
                        }

                        etTitle.dismissDropDown();

                        // Manual movie registration remains available
                        Toast.makeText(
                                RegistrationActivity.this,
                                "Online suggestions unavailable. "
                                        + "You can enter the movie manually.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // ==========================================
    // AUTOMATICALLY FILL MOVIE INFORMATION
    // ==========================================

    private void fillMovieInformation(Movie movie) {

        if (movie == null) {
            return;
        }

        fillingMovie = true;

        // Cancel previous search requests
        searchRequestId++;

        searchHandler.removeCallbacksAndMessages(null);

        // Remember the selected TMDB movie
        selectedMovie = movie;

        // Automatically fill the title
        etTitle.setText(movie.getTitle(), false);

        etTitle.setSelection(etTitle.getText().length());

        // Automatically fill the release year
        etYear.setText(
                movie.getYear() > 0
                        ? String.valueOf(movie.getYear())
                        : "");

        // Automatically select the genre
        selectGenre(movie.getGenre());

        // Close the suggestions
        suggestionAdapter.setMovies(new ArrayList<>());

        etTitle.dismissDropDown();

        fillingMovie = false;
    }

    // ==========================================
    // LOAD EXISTING MOVIE INFORMATION
    // ==========================================

    private void loadMovieInformation() {

        tvRegistrationTitle.setText("Edit Movie");

        btnSave.setText("Save Changes");

        etTitle.setText(existingMovie.getTitle(), false);

        etYear.setText(existingMovie.getYear() > 0
                ? String.valueOf(existingMovie.getYear())
                : "");

        selectGenre(existingMovie.getGenre());

        String status = existingMovie.getStatus();

        if ("Watched".equals(status)) {

            rgStatus.check(R.id.rbWatched);

        } else if ("Watching".equals(status)) {

            rgStatus.check(R.id.rbWatching);

        } else {

            rgStatus.check(R.id.rbWantToWatch);
        }

        // Restore streaming platforms
        String platforms = existingMovie.getPlatforms();

        cbNetflix.setChecked(
                containsPlatform(platforms, "Netflix"));

        cbPrimeVideo.setChecked(
                containsPlatform(platforms, "Prime Video"));

        cbDisneyPlus.setChecked(
                containsPlatform(platforms, "Disney+"));

        cbHboMax.setChecked(
                containsPlatform(platforms, "HBO Max"));

        cbAppleTvPlus.setChecked(
                containsPlatform(platforms, "Apple TV+"));

        // Restore the existing rating
        rbRating.setRating(existingMovie.getRating());

        updateRatingAvailability();
    }

    // ==========================================
    // SELECT THE MOVIE GENRE
    // ==========================================

    private void selectGenre(String genre) {

        if (genre == null || genre.trim().isEmpty()) {
            return;
        }

        List<String> genres = new ArrayList<>();

        for (int i = 0; i < spGenre.getCount(); i++) {

            String item =
                    spGenre.getItemAtPosition(i).toString();

            genres.add(item);

            if (genre.equalsIgnoreCase(item)) {

                spGenre.setSelection(i);
                return;
            }
        }

        // Add TMDB genres not already in the spinner
        genres.add(genre);

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        genres) {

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

                        return textView;
                    }
                };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spGenre.setAdapter(adapter);

        spGenre.setSelection(genres.size() - 1);
    }

    // ==========================================
    // MANAGE PERSONAL RATINGS
    // ==========================================

    private void updateRatingAvailability() {

        // Check whether the movie is watched
        boolean watched =
                rgStatus.getCheckedRadioButtonId() == R.id.rbWatched;

        // Allow interaction only for watched movies
        rbRating.setIsIndicator(!watched);
        rbRating.setEnabled(watched);
        rbRating.setClickable(watched);
        rbRating.setFocusable(watched);

        // Set the visual appearance
        rbRating.setAlpha(watched ? 1.0f : 0.4f);

        // Clear ratings for unwatched movies
        if (!watched) {
            rbRating.setRating(0);
        }
    }

    // ==========================================
    // GET SELECTED WATCH STATUS
    // ==========================================

    private String getSelectedStatus() {

        int selectedId = rgStatus.getCheckedRadioButtonId();

        if (selectedId == R.id.rbWatched) {

            return "Watched";

        } else if (selectedId == R.id.rbWatching) {

            return "Watching";
        }

        return "Want to Watch";
    }

    // ==========================================
    // GET SELECTED STREAMING PLATFORMS
    // ==========================================

    private String getSelectedPlatforms() {

        List<String> platforms = new ArrayList<>();

        if (cbNetflix.isChecked()) {
            platforms.add("Netflix");
        }

        if (cbPrimeVideo.isChecked()) {
            platforms.add("Prime Video");
        }

        if (cbDisneyPlus.isChecked()) {
            platforms.add("Disney+");
        }

        if (cbHboMax.isChecked()) {
            platforms.add("HBO Max");
        }

        if (cbAppleTvPlus.isChecked()) {
            platforms.add("Apple TV+");
        }

        return TextUtils.join(", ", platforms);
    }

    private boolean containsPlatform(
            String platforms, String platform) {

        if (platforms == null) {
            return false;
        }

        for (String item : platforms.split(",")) {

            if (item.trim().equalsIgnoreCase(platform)) {

                return true;
            }
        }

        return false;
    }

    // ==========================================
    // SAVE OR UPDATE THE MOVIE
    // ==========================================

    private void saveMovie() {

        String title = etTitle.getText().toString().trim();

        String yearText = etYear.getText().toString().trim();

        // Validate the movie title
        if (title.isEmpty()) {

            etTitle.setError("Enter a movie title");

            etTitle.requestFocus();

            return;
        }

        int year = 0;

        boolean unknownYearAllowed =
                (editMode && existingMovie.getYear() == 0)
                        || (selectedMovie != null
                        && selectedMovie.getYear() == 0
                        && title.equalsIgnoreCase(
                        selectedMovie.getTitle()));

        // Validate the release year
        if (!(unknownYearAllowed && yearText.isEmpty())) {

            if (!yearText.matches("[1-9][0-9]{3}")) {

                etYear.setError(
                        "Enter a valid four-digit year");

                etYear.requestFocus();

                return;
            }

            year = Integer.parseInt(yearText);
        }

        // Validate the selected genre
        if (spGenre.getSelectedItem() == null) {

            Toast.makeText(
                    this,
                    "Please select a genre.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String genre =
                spGenre.getSelectedItem().toString();

        String status = getSelectedStatus();

        String platforms = getSelectedPlatforms();

        int rating = "Watched".equals(status)
                ? (int) rbRating.getRating()
                : 0;

        // Create the movie using personal preferences
        Movie movie = new Movie(
                movieId,
                title,
                genre,
                year,
                status,
                platforms,
                rating
        );

        movie.setOnlineResult(false);

        // Preserve the TMDB identity only if the movie
        // title and release year still match
        int tmdbId = 0;

        if (!editMode
                && selectedMovie != null
                && title.equalsIgnoreCase(
                selectedMovie.getTitle())
                && year == selectedMovie.getYear()) {

            tmdbId = selectedMovie.getId();

            movie.setPosterUrl(
                    selectedMovie.getPosterUrl());
        }

        btnSave.setEnabled(false);

        try {

            if (editMode) {

                // Preserve the existing poster
                movie.setPosterUrl(
                        existingMovie.getPosterUrl());

                boolean updated =
                        database.updateMovie(movie);

                if (updated) {

                    Toast.makeText(
                            this,
                            "Movie updated successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    setResult(RESULT_OK);

                    finish();

                } else {

                    Toast.makeText(
                            this,
                            "Unable to update movie. "
                                    + "Check for duplicates.",
                            Toast.LENGTH_SHORT
                    ).show();
                }

            } else {

                // Save the movie and its optional TMDB ID
                long result =
                        database.insertMovie(movie, tmdbId);

                if (result != -1) {

                    Toast.makeText(
                            this,
                            "Movie added to your watchlist!",
                            Toast.LENGTH_SHORT
                    ).show();

                    setResult(RESULT_OK);

                    finish();

                } else {

                    Toast.makeText(
                            this,
                            "Movie already exists or "
                                    + "could not be saved.",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to save movie.",
                    Toast.LENGTH_SHORT
            ).show();

        } finally {

            btnSave.setEnabled(true);
        }
    }

    // ==========================================
    // MOVIE SUGGESTION ADAPTER WITH POSTERS
    // ==========================================

    private class MovieSuggestionAdapter
            extends BaseAdapter implements Filterable {

        private final List<Movie> suggestions =
                new ArrayList<>();

        public void setMovies(List<Movie> movies) {

            suggestions.clear();

            suggestions.addAll(movies);

            notifyDataSetChanged();
        }

        @Override
        public int getCount() {

            return suggestions.size();
        }

        @Override
        public Movie getItem(int position) {

            return suggestions.get(position);
        }

        @Override
        public long getItemId(int position) {

            return getItem(position).getId();
        }

        @Override
        public View getView(
                int position,
                View convertView,
                ViewGroup parent) {

            Movie movie = getItem(position);

            // Create the horizontal suggestion card
            LinearLayout row = new LinearLayout(
                    RegistrationActivity.this);

            row.setOrientation(LinearLayout.HORIZONTAL);

            row.setGravity(Gravity.CENTER_VERTICAL);

            row.setPadding(
                    dp(12), dp(8), dp(12), dp(8));

            row.setMinimumHeight(dp(80));

            row.setBackgroundColor(
                    Color.parseColor("#242428"));

            // Create the movie poster
            ImageView poster = new ImageView(
                    RegistrationActivity.this);

            LinearLayout.LayoutParams posterParams =
                    new LinearLayout.LayoutParams(
                            dp(42), dp(63));

            posterParams.setMarginEnd(dp(12));

            poster.setLayoutParams(posterParams);

            poster.setScaleType(
                    ImageView.ScaleType.CENTER_CROP);

            poster.setContentDescription(
                    movie.getTitle() + " poster");

            Glide.with(RegistrationActivity.this)
                    .load(movie.getPosterUrl())
                    .placeholder(R.drawable.ic_mw_logo)
                    .error(R.drawable.ic_mw_logo)
                    .centerCrop()
                    .into(poster);

            row.addView(poster);

            // Create the movie information container
            LinearLayout information = new LinearLayout(
                    RegistrationActivity.this);

            information.setOrientation(
                    LinearLayout.VERTICAL);

            information.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1));

            // Movie title
            TextView title = new TextView(
                    RegistrationActivity.this);

            title.setText(movie.getTitle());

            title.setTextColor(Color.WHITE);

            title.setTextSize(15);

            title.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD);

            title.setMaxLines(2);

            title.setEllipsize(TextUtils.TruncateAt.END);

            information.addView(title);

            // Movie genre and release year
            TextView details = new TextView(
                    RegistrationActivity.this);

            String year = movie.getYear() > 0
                    ? String.valueOf(movie.getYear())
                    : "Unknown year";

            details.setText(
                    year + " · " + movie.getGenre());

            details.setTextColor(
                    Color.parseColor("#A1A1AA"));

            details.setTextSize(12);

            details.setPadding(0, dp(5), 0, 0);

            information.addView(details);

            row.addView(information);

            return row;
        }

        // TMDB handles the actual online filtering
        private final Filter filter = new Filter() {

            @Override
            protected FilterResults performFiltering(
                    CharSequence constraint) {

                return new FilterResults();
            }

            @Override
            protected void publishResults(
                    CharSequence constraint,
                    FilterResults results) {

                // Keep the results received from TMDB
                results.count = getCount();
            }

            @Override
            public CharSequence convertResultToString(
                    Object resultValue) {

                if (resultValue instanceof Movie) {

                    return ((Movie) resultValue).getTitle();
                }

                return "";
            }
        };

        @Override
        public Filter getFilter() {

            return filter;
        }
    }

    // Convert density-independent pixels
    private int dp(int value) {

        return Math.round(value
                * getResources()
                .getDisplayMetrics().density);
    }

    // ==========================================
    // CLEAN UP
    // ==========================================

    @Override
    protected void onPause() {

        searchRequestId++;

        searchHandler.removeCallbacksAndMessages(null);

        if (etTitle != null) {

            etTitle.dismissDropDown();
        }

        super.onPause();
    }

    @Override
    protected void onDestroy() {

        searchRequestId++;

        searchHandler.removeCallbacksAndMessages(null);

        if (database != null) {

            database.close();
        }

        super.onDestroy();
    }
}