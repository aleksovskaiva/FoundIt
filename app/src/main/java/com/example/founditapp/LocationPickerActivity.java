package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.annotations.MarkerOptions;

import java.util.Locale;

public class LocationPickerActivity
        extends AppCompatActivity {

    private MapView mapView;//komponenta od MapLibre so vgradeni funkcionalnosti
    private LatLng selectedPoint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize MapLibre before creating MapView
        MapLibre.getInstance(this);

        setContentView(R.layout.activity_location_picker);

        FrameLayout container =
                findViewById(R.id.mapContainer);

        TextView coordinates =
                findViewById(R.id.textCoordinates);

        Button btnUseLocation =
                findViewById(R.id.btnUseLocation);

        mapView = new MapView(this);

        container.addView(mapView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(map -> {

            map.setStyle(
                    "https://tiles.openfreemap.org/styles/liberty",
                    style -> {

                        LatLng skopje = new LatLng(
                                41.9981, 21.4254
                        );

                        map.moveCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                        skopje, 12.0
                                )
                        );

                        map.addOnMapClickListener(point -> {

                            selectedPoint = point;

                            // Remove the previous marker
                            map.clear();

                            map.addMarker(
                                    new MarkerOptions()
                                            .position(point)
                                            .title("Selected location")
                            );

                            coordinates.setText(
                                    String.format(
                                            Locale.US,
                                            "Latitude: %.5f\nLongitude: %.5f",
                                            point.getLatitude(),
                                            point.getLongitude()
                                    )
                            );

                            return true;
                        });
                    }
            );
        });

        btnUseLocation.setOnClickListener(v -> {

            if (selectedPoint == null) {
                Toast.makeText(
                        this,
                        "Please select a point on the map.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            Intent result = new Intent();

            result.putExtra(
                    "latitude",
                    selectedPoint.getLatitude()
            );

            result.putExtra(
                    "longitude",
                    selectedPoint.getLongitude()
            );

            setResult(RESULT_OK, result);
            finish();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        mapView.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    protected void onPause() {
        mapView.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        mapView.onStop();
        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        mapView.onDestroy();
        super.onDestroy();
    }
}
