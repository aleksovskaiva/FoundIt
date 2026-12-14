
package com.example.founditapp;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.IconFactory;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class LocationsFragment extends Fragment {

    private MapView mapView;
    private MapLibreMap map;
    private TextView textMapEmpty;

    private boolean styleReady = false;
    private boolean cameraFocused = false;

    // Connect each map marker to its Item
    private final Map<Marker, Item> markerItems =
            new HashMap<>();

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // Initialize MapLibre
        MapLibre.getInstance(requireContext());

        View view = inflater.inflate(
                R.layout.fragment_locations,
                container,
                false
        );

        FrameLayout mapContainer =
                view.findViewById(R.id.mapContainer);

        textMapEmpty =
                view.findViewById(R.id.textMapEmpty);

        // Create an interactive MapView
        mapView = new MapView(requireContext());

        mapContainer.addView(
                mapView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(readyMap -> {

            if (!isAdded()) {
                return;
            }

            map = readyMap;

            // Default view: Skopje
            map.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            new LatLng(41.9981, 21.4254),
                            12.0
                    )
            );

            // Open details when a marker is tapped
            map.setOnMarkerClickListener(marker -> {

                Item selectedItem =
                        markerItems.get(marker);

                if (selectedItem != null) {
                    openItemDetails(selectedItem);
                    return true;
                }

                return false;
            });

            // Load the OpenFreeMap map style
            map.setStyle(
                    "https://tiles.openfreemap.org/styles/liberty",
                    style -> {
                        styleReady = true;
                        loadItemMarkers();
                        focusOnSelectedItem(map);
                    }
            );
        });

        return view;
    }

    // Read LOST and FOUND items from SQLite
    private void loadItemMarkers() {

        if (!styleReady || map == null || !isAdded()) {
            return;
        }

        // Remove old markers before refreshing
        map.clear();
        markerItems.clear();

        int markerCount = 0;
        LatLng firstPosition = null;

        try (DatabaseHelper database =
                     new DatabaseHelper(requireContext());

             Cursor cursor =
                     database.getItemsWithCoordinates()) {

            while (cursor.moveToNext()) {

                String id = cursor.getString(
                        cursor.getColumnIndexOrThrow("_id")
                );

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("name")
                );

                String description = cursor.getString(
                        cursor.getColumnIndexOrThrow("description")
                );

                String location = cursor.getString(
                        cursor.getColumnIndexOrThrow("location")
                );

                String status = cursor.getString(
                        cursor.getColumnIndexOrThrow("status")
                );

                String photoUri = cursor.getString(
                        cursor.getColumnIndexOrThrow("photo_uri")
                );

                double latitude = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("latitude")
                );

                double longitude = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("longitude")
                );

                // Create Item object from database row
                Item item = new Item(
                        id,
                        name,
                        description,
                        location,
                        status,
                        android.R.drawable.ic_menu_gallery
                );

                item.setPhotoUri(photoUri);

                LatLng position =
                        new LatLng(latitude, longitude);

                // Create marker with item thumbnail
                Bitmap pinBitmap = createPhotoPin(item);

                Marker marker = map.addMarker(
                        new MarkerOptions()
                                .position(position)
                                .title(item.getName())
                                .icon(
                                        IconFactory
                                                .getInstance(requireContext())
                                                .fromBitmap(pinBitmap)
                                )
                );

                // Remember which item belongs to the pin
                markerItems.put(marker, item);

                if (firstPosition == null) {
                    firstPosition = position;
                }

                markerCount++;
            }

            textMapEmpty.setVisibility(
                    markerCount == 0
                            ? View.VISIBLE
                            : View.GONE
            );

            // Move camera to a reported item once
            if (!cameraFocused && firstPosition != null) {

                map.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                firstPosition,
                                13.0
                        )
                );

                cameraFocused = true;
            }

        } catch (Exception e) {

            textMapEmpty.setText(
                    "Could not load reported items."
            );

            textMapEmpty.setVisibility(View.VISIBLE);
        }
    }

    // Create a small photo marker with colored border
    private Bitmap createPhotoPin(Item item) {

        Bitmap output = Bitmap.createBitmap(
                96,
                116,
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(output);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        boolean found =
                "FOUND".equalsIgnoreCase(item.getStatus());

        int pinColor = Color.parseColor(
                found ? "#347A5D" : "#A14D4D"
        );

        // Colored rounded marker background
        paint.setColor(pinColor);

        canvas.drawRoundRect(
                new RectF(2, 2, 94, 94),
                14,
                14,
                paint
        );

        // Bottom pointer
        Path pointer = new Path();

        pointer.moveTo(36, 90);
        pointer.lineTo(48, 112);
        pointer.lineTo(60, 90);
        pointer.close();

        canvas.drawPath(pointer, paint);

        // White inner background
        paint.setColor(Color.WHITE);

        canvas.drawRoundRect(
                new RectF(7, 7, 89, 89),
                10,
                10,
                paint
        );

        Bitmap photo = loadSmallPhoto(
                item.getPhotoUri()
        );

        if (photo != null) {

            // Center-crop the image into a square
            int w = photo.getWidth();
            int h = photo.getHeight();
            int side = Math.min(w, h);

            int left = (w - side) / 2;
            int top = (h - side) / 2;

            Rect source = new Rect(
                    left,
                    top,
                    left + side,
                    top + side
            );

            RectF destination = new RectF(
                    11, 11, 85, 85
            );

            // Rounded image corners
            Path clipping = new Path();

            clipping.addRoundRect(
                    destination,
                    8,
                    8,
                    Path.Direction.CW
            );

            canvas.save();
            canvas.clipPath(clipping);

            canvas.drawBitmap(
                    photo,
                    source,
                    destination,
                    new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG)
            );

            canvas.restore();

            photo.recycle();

        } else {

            // Placeholder when no photo exists
            paint.setColor(Color.parseColor("#5C4033"));
            paint.setTextSize(34);
            paint.setTextAlign(Paint.Align.CENTER);

            String name = item.getName();

            String letter =
                    name == null || name.isEmpty()
                            ? "?"
                            : name.substring(0, 1).toUpperCase();

            canvas.drawText(letter, 48, 59, paint);
        }

        return output;
    }

    // Load a downsampled image to save memory
    private Bitmap loadSmallPhoto(String photoUri) {

        if (photoUri == null || photoUri.isEmpty()) {
            return null;
        }

        try {

            Uri uri = Uri.parse(photoUri);

            BitmapFactory.Options bounds =
                    new BitmapFactory.Options();

            bounds.inJustDecodeBounds = true;

            try (InputStream input =
                         requireContext()
                                 .getContentResolver()
                                 .openInputStream(uri)) {

                BitmapFactory.decodeStream(
                        input, null, bounds
                );
            }

            int sampleSize = 1;

            while (bounds.outWidth / sampleSize > 160 ||
                    bounds.outHeight / sampleSize > 160) {

                sampleSize *= 2;
            }

            BitmapFactory.Options options =
                    new BitmapFactory.Options();

            options.inSampleSize = sampleSize;

            try (InputStream input =
                         requireContext()
                                 .getContentResolver()
                                 .openInputStream(uri)) {

                return BitmapFactory.decodeStream(
                        input, null, options
                );
            }

        } catch (Exception e) {
            return null;
        }
    }

    // Open the existing DetailsActivity
    private void openItemDetails(Item item) {

        Intent intent = new Intent(
                requireContext(),
                DetailsActivity.class
        );

        intent.putExtra("item_id", item.getId());
        intent.putExtra("item_name", item.getName());
        intent.putExtra("item_status", item.getStatus());

        intent.putExtra(
                "item_description",
                item.getDescription()
        );

        intent.putExtra(
                "item_location",
                item.getLocation()
        );

        intent.putExtra(
                "item_photo_uri",
                item.getPhotoUri()
        );

        intent.putExtra(
                "item_image",
                item.getImageResId()
        );

        startActivity(intent);
    }

    // MapView lifecycle
    @Override
    public void onStart() {
        super.onStart();

        if (mapView != null) {
            mapView.onStart();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mapView != null) {
            mapView.onResume();
        }

        // Refresh markers when returning to Locations
        if (styleReady) {
            loadItemMarkers();
        }
    }

    @Override
    public void onPause() {
        if (mapView != null) {
            mapView.onPause();
        }

        super.onPause();
    }

    @Override
    public void onStop() {
        if (mapView != null) {
            mapView.onStop();
        }

        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();

        if (mapView != null) {
            mapView.onLowMemory();
        }
    }

    @Override
    public void onSaveInstanceState(
            @NonNull Bundle outState) {

        super.onSaveInstanceState(outState);

        if (mapView != null) {
            mapView.onSaveInstanceState(outState);
        }
    }

    @Override
    public void onDestroyView() {

        if (mapView != null) {
            mapView.onDestroy();
            mapView = null;
        }

        map = null;
        styleReady = false;
        cameraFocused = false;
        markerItems.clear();

        super.onDestroyView();
    }


    private void focusOnSelectedItem(MapLibreMap map) {

        Bundle args = getArguments();

        if (args == null ||
                !args.containsKey("focus_latitude") ||
                !args.containsKey("focus_longitude")) {
            return;
        }

        double latitude =
                args.getDouble("focus_latitude");

        double longitude =
                args.getDouble("focus_longitude");

        // Move map to the selected item's coordinates
        map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        new LatLng(latitude, longitude),
                        16.0
                )
        );
    }

}
