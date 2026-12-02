package com.example.moviewatchlist;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button; //here new import
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MenuActivity extends AppCompatActivity {

    Button btnAddMovie, btnViewMovies, btnSearch, btnAbout, btnExit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        btnAddMovie = findViewById(R.id.btnAddMovie);
        btnViewMovies = findViewById(R.id.btnViewMovies);
        btnSearch = findViewById(R.id.btnSearch);
        btnAbout = findViewById(R.id.btnAbout);
        btnExit = findViewById(R.id.btnExit);

        // adding movies activity
        btnAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MenuActivity.this,
                        RegistrationActivity.class);
                startActivity(intent);
            }
        });

        // viewing movies activity
        btnViewMovies.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MenuActivity.this,
                        MovieListActivity.class);
                startActivity(intent);
            }
        });

        // searching movies activity
        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MenuActivity.this,
                        MovieListActivity.class);
                intent.putExtra("searchMode", true);
                startActivity(intent);
            }
        });

        // about activity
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

        // for exiting activity
        btnExit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}