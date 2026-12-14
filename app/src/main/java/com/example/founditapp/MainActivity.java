package com.example.founditapp;

import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import android.view.View;
import android.content.Intent;
public class MainActivity extends AppCompatActivity {

    View btnHome, btnLost, btnFound, btnLocations;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        // Gi povrzuvame kopcinjata od XML
        btnHome = findViewById(R.id.btnHome);
        btnLost = findViewById(R.id.btnLost);
        btnFound = findViewById(R.id.btnFound);
        btnLocations = findViewById(R.id.btnLocations);

        // Pri prvoto otvaranje prikazi HomeFragment
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }

        // Reakcija na klik na kopcinjata
        btnHome.setOnClickListener(v ->
                loadFragment(new HomeFragment()));

        btnLost.setOnClickListener(v ->
                loadFragment(new LostItemsFragment()));

        btnFound.setOnClickListener(v ->
                loadFragment(new FoundItemsFragment()));

        btnLocations.setOnClickListener(v ->
                loadFragment(new LocationsFragment()));

        handleMapRequest(getIntent());
    }

    // Funkcija za menuvanje na fragment koja pogore ja povikuvam za sekoj poseben fragment
    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }


    private void handleMapRequest(Intent intent) {

        if (intent == null ||
                !intent.getBooleanExtra("open_item_map", false)) {
            return;
        }

        double latitude = intent.getDoubleExtra(
                "focus_latitude",
                Double.NaN
        );

        double longitude = intent.getDoubleExtra(
                "focus_longitude",
                Double.NaN
        );

        if (Double.isNaN(latitude) ||
                Double.isNaN(longitude)) {
            return;
        }

        // Create the existing Locations fragment
        LocationsFragment fragment =
                new LocationsFragment();

        // Send coordinates to the fragment
        Bundle args = new Bundle();

        args.putDouble("focus_latitude", latitude);
        args.putDouble("focus_longitude", longitude);

        fragment.setArguments(args);

        // Display the map instead of Home
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();

        intent.removeExtra("open_item_map");
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        setIntent(intent);
        handleMapRequest(intent);
    }

}

