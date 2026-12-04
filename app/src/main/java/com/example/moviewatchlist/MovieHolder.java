package com.example.moviewatchlist;

import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class MovieHolder extends RecyclerView.ViewHolder {

    // ImageView for displaying the movie poster
    public final ImageView imgPoster;

    // Constructor
    public MovieHolder(@NonNull View itemView) {
        super(itemView);

        // Connect the ImageView to movie_design.xml
        imgPoster = itemView.findViewById(R.id.imgPoster);
    }
}