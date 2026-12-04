package com.example.moviewatchlist;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class MovieAdapter extends RecyclerView.Adapter<MovieHolder> {

    // List of movies displayed in the RecyclerView
    private final List<Movie> movies = new ArrayList<>();

    private final OnMovieClickListener listener;

    // Movie card actions
    public interface OnMovieClickListener {

        void onMovieClick(Movie movie);

        void onEditClick(Movie movie);

        void onDeleteClick(Movie movie);
    }

    // Constructor
    public MovieAdapter(List<Movie> movies,
                        OnMovieClickListener listener) {

        if (movies != null) {
            this.movies.addAll(movies);
        }

        this.listener = listener;
    }

    // Create the movie card
    @NonNull
    @Override
    public MovieHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.movie_design, parent, false);

        return new MovieHolder(view);
    }

    // Display movie information
    @Override
    public void onBindViewHolder(
            @NonNull MovieHolder holder, int position) {

        Movie movie = movies.get(position);

        TextView tvTitle =
                holder.itemView.findViewById(R.id.tvTitle);

        TextView tvGenre =
                holder.itemView.findViewById(R.id.tvGenre);

        TextView tvYear =
                holder.itemView.findViewById(R.id.tvYear);

        TextView tvStatus =
                holder.itemView.findViewById(R.id.tvStatus);

        ImageButton btnEdit =
                holder.itemView.findViewById(R.id.btnEdit);

        ImageButton btnDelete =
                holder.itemView.findViewById(R.id.btnDelete);

        // Display title, genre and release year
        tvTitle.setText(movie.getTitle());
        tvGenre.setText(movie.getGenre());

        tvYear.setText(movie.getYear() > 0
                ? String.valueOf(movie.getYear())
                : "Unknown year");

        // Distinguish online movies from saved movies
        if (movie.isOnlineResult()) {

            tvStatus.setText("Online Result");

            // Unsaved movies cannot be edited or deleted
            btnEdit.setVisibility(View.GONE);
            btnDelete.setVisibility(View.GONE);

            applyStatusStyle(tvStatus, "Online Result");

        } else {

            tvStatus.setText(movie.getStatus());

            btnEdit.setVisibility(View.VISIBLE);
            btnDelete.setVisibility(View.VISIBLE);

            applyStatusStyle(tvStatus, movie.getStatus());
        }

        // Clear the previous poster
        Glide.with(holder.itemView).clear(holder.imgPoster);

        // Display the logo as a temporary placeholder
        holder.imgPoster.setImageResource(R.drawable.ic_mw_logo);

        // Prevent incorrect posters on recycled cards
        Object requestToken = new Object();

        holder.itemView.setTag(R.id.imgPoster, requestToken);

        // Check whether a poster URL already exists
        String posterUrl = movie.getPosterUrl();

        if (posterUrl != null && !posterUrl.isEmpty()) {

            // Load the poster directly from TMDB
            loadPoster(holder, posterUrl);

        } else if (!movie.isOnlineResult()
                && movie.getTitle() != null
                && !movie.getTitle().trim().isEmpty()) {

            // Retrieve posters for personal watchlist movies
            TMDBHelper.getMoviePoster(
                    movie.getTitle(),
                    String.valueOf(movie.getYear()),
                    result -> {

                        // Check that the card still belongs
                        // to the same movie
                        if (holder.itemView.getTag(R.id.imgPoster)
                                != requestToken) {
                            return;
                        }

                        if (result != null && !result.isEmpty()) {

                            // Store the retrieved poster URL
                            movie.setPosterUrl(result);

                            loadPoster(holder, result);
                        }
                    });
        }

        // Open movie details
        holder.itemView.setOnClickListener(v -> {

            int currentPosition =
                    holder.getAdapterPosition();

            if (listener != null
                    && currentPosition != RecyclerView.NO_POSITION) {

                listener.onMovieClick(
                        movies.get(currentPosition));
            }
        });

        // Edit a saved movie
        btnEdit.setOnClickListener(v -> {

            int currentPosition =
                    holder.getAdapterPosition();

            if (listener != null
                    && currentPosition != RecyclerView.NO_POSITION) {

                Movie selectedMovie = movies.get(currentPosition);

                if (!selectedMovie.isOnlineResult()) {
                    listener.onEditClick(selectedMovie);
                }
            }
        });

        // Delete a saved movie
        btnDelete.setOnClickListener(v -> {

            int currentPosition =
                    holder.getAdapterPosition();

            if (listener != null
                    && currentPosition != RecyclerView.NO_POSITION) {

                Movie selectedMovie = movies.get(currentPosition);

                if (!selectedMovie.isOnlineResult()) {
                    listener.onDeleteClick(selectedMovie);
                }
            }
        });
    }

    // Load the movie poster using Glide
    private void loadPoster(MovieHolder holder, String posterUrl) {

        Glide.with(holder.itemView)
                .load(posterUrl)
                .centerCrop()
                .placeholder(R.drawable.ic_mw_logo)
                .error(R.drawable.ic_mw_logo)
                .into(holder.imgPoster);
    }

    // Apply different colors to movie status badges
    private void applyStatusStyle(TextView textView, String status) {

        GradientDrawable background = new GradientDrawable();

        float density = textView.getResources()
                .getDisplayMetrics().density;

        background.setCornerRadius(12 * density);

        if ("Watched".equalsIgnoreCase(status)) {

            background.setColor(Color.parseColor("#06472C"));
            textView.setTextColor(Color.parseColor("#5CF59A"));

        } else if ("Watching".equalsIgnoreCase(status)) {

            background.setColor(Color.parseColor("#422D08"));
            textView.setTextColor(Color.parseColor("#FFD166"));

        } else if ("Online Result".equalsIgnoreCase(status)) {

            background.setColor(Color.parseColor("#172554"));
            textView.setTextColor(Color.parseColor("#93C5FD"));

        } else {

            background.setColor(Color.parseColor("#450A0A"));
            textView.setTextColor(Color.parseColor("#FCA5A5"));
        }

        textView.setBackground(background);
    }

    // Clear image requests when a movie card is recycled
    @Override
    public void onViewRecycled(@NonNull MovieHolder holder) {

        holder.itemView.setTag(R.id.imgPoster, null);

        Glide.with(holder.itemView).clear(holder.imgPoster);

        super.onViewRecycled(holder);
    }

    // Update the movie list with new search results
    public void setMovies(List<Movie> newMovies) {

        movies.clear();

        if (newMovies != null) {
            movies.addAll(newMovies);
        }

        notifyDataSetChanged();
    }

    // Return the total number of displayed movies
    @Override
    public int getItemCount() {
        return movies.size();
    }
}