package com.example.moviewatchlist;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    Button btnAddMovie, btnViewMovies, btnSearch, btnAbout, btnExit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        // Connect buttons with XML
        btnAddMovie = findViewById(R.id.btnAddMovie);
        btnViewMovies = findViewById(R.id.btnViewMovies);
        btnSearch = findViewById(R.id.btnSearch);
        btnAbout = findViewById(R.id.btnAbout);
        btnExit = findViewById(R.id.btnExit);

        // Add Movie
        btnAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MenuActivity.this,
                        RegistrationActivity.class);
                startActivity(intent);
            }
        });

        // View Movies
        btnViewMovies.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MenuActivity.this,
                        MovieListActivity.class);
                startActivity(intent);
            }
        });

        // Search
        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MenuActivity.this,
                        MovieListActivity.class);
                intent.putExtra("searchMode", true);
                startActivity(intent);
            }
        });

        // About
        btnAbout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MenuActivity.this)
                        .setTitle("About")
                        .setMessage("Movie Watchlist\nTrack what you watch.")
                        .setPositiveButton("OK", null)
                        .show();
            }
        });

        // Exit
        btnExit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}