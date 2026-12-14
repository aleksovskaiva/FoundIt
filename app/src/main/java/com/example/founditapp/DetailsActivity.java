
package com.example.founditapp;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_details);

        // Connect Java to XML
        ImageView imageItem =
                findViewById(R.id.imageItemDetails);

        TextView textName =
                findViewById(R.id.textItemNameDetails);

        TextView textStatus =
                findViewById(R.id.textItemStatusDetails);

        TextView textDescription =
                findViewById(R.id.textItemDescriptionDetails);

        TextView textLocation =
                findViewById(R.id.textItemLocationDetails);

        Button btnBack =
                findViewById(R.id.btnDetailsBack);


// SHOW ON MAP BUTTON
        Button btnShowOnMap =
                findViewById(R.id.btnShowOnMap);

// Get selected item ID
        String itemId =
                getIntent().getStringExtra("item_id");


// DATE POSTED
        TextView textDatePosted =
                findViewById(R.id.textDatePosted);

        long postedAt;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            postedAt = database.getItemPostedAt(itemId);
        }

        if (postedAt > 0) {

            SimpleDateFormat formatter =
                    new SimpleDateFormat(
                            "dd MMMM yyyy, HH:mm",
                            Locale.ENGLISH
                    );

            String formattedDate =
                    formatter.format(new Date(postedAt));

            textDatePosted.setText(
                    "DATE POSTED\n" + formattedDate
            );

            textDatePosted.setVisibility(View.VISIBLE);

        } else {

            textDatePosted.setVisibility(View.GONE);
        }


// Read coordinates from SQLite
        double[] coordinates;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            coordinates = database.getItemCoordinates(itemId);
        }

// Only show button if coordinates exist
        if (coordinates != null) {

            btnShowOnMap.setVisibility(View.VISIBLE);

            btnShowOnMap.setOnClickListener(v -> {

                Intent intent = new Intent(
                        this,
                        MainActivity.class
                );

                intent.addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP |
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                );

                intent.putExtra("open_item_map", true);

                intent.putExtra(
                        "focus_latitude",
                        coordinates[0]
                );

                intent.putExtra(
                        "focus_longitude",
                        coordinates[1]
                );

                startActivity(intent);
                finish();
            });

        } else {

            btnShowOnMap.setVisibility(View.GONE);
        }

        // Receive item information
        String name =
                getIntent().getStringExtra("item_name");

        String status =
                getIntent().getStringExtra("item_status");

        String description =
                getIntent().getStringExtra("item_description");

        String location =
                getIntent().getStringExtra("item_location");

        String photoUri =
                getIntent().getStringExtra("item_photo_uri");

        int imageResId = getIntent().getIntExtra(
                "item_image",
                android.R.drawable.ic_menu_gallery
        );

        // Display text
        textName.setText(name);
        textStatus.setText(status);
        textDescription.setText(description);
        textLocation.setText(location);


// DATE LOST / FOUND
        TextView textEventDateDetails =
                findViewById(R.id.textEventDateDetails);

        long eventDate;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            eventDate = database.getItemEventDate(itemId);
        }

        if (eventDate > 0) {

            SimpleDateFormat eventFormatter =
                    new SimpleDateFormat(
                            "dd MMMM yyyy",
                            Locale.ENGLISH
                    );

            String formattedEventDate =
                    eventFormatter.format(new Date(eventDate));

            String dateLabel =
                    "FOUND".equalsIgnoreCase(status)
                            ? "DATE FOUND"
                            : "DATE LOST";

            textEventDateDetails.setText(
                    dateLabel + "\n" + formattedEventDate
            );

            textEventDateDetails.setVisibility(View.VISIBLE);

        } else {

            textEventDateDetails.setVisibility(View.GONE);
        }


        // LOST = red, FOUND = green
        if ("LOST".equalsIgnoreCase(status)) {
            textStatus.setTextColor(
                    Color.parseColor("#9C4545")
            );
        } else {
            textStatus.setTextColor(
                    Color.parseColor("#347A5D")
            );
        }

        // Display photo
        if (photoUri != null && !photoUri.isEmpty()) {
            try {
                imageItem.setImageURI(Uri.parse(photoUri));

                if (imageItem.getDrawable() == null) {
                    imageItem.setImageResource(imageResId);
                } else {
                    imageItem.setScaleType(
                            ImageView.ScaleType.CENTER_CROP
                    );
                }

            } catch (Exception e) {
                imageItem.setImageResource(imageResId);
            }

        } else {
            imageItem.setImageResource(imageResId);

            if (imageResId !=
                    android.R.drawable.ic_menu_gallery) {

                imageItem.setScaleType(
                        ImageView.ScaleType.CENTER_CROP
                );
            }
        }

        // Back to the list
        btnBack.setOnClickListener(v -> finish());
    }


    private void showReporterContact() {

        View sectionReporter =
                findViewById(R.id.sectionReporter);

        if (sectionReporter == null) {
            return;
        }

        // Hidden unless a valid reporter is found
        sectionReporter.setVisibility(View.GONE);

        String itemId =
                getIntent().getStringExtra("item_id");

        String itemName =
                getIntent().getStringExtra("item_name");

        String itemStatus =
                getIntent().getStringExtra("item_status");

        // Read the reporter from SQLite

        DatabaseHelper.ItemReporter reporter;
        long reporterUserId;

        try (DatabaseHelper db =
                     new DatabaseHelper(this)) {

            reporter = db.getItemReporter(
                    itemId,
                    itemName,
                    itemStatus
            );

            reporterUserId = db.getItemOwnerId(itemId);
        }


        if (reporter == null) {
            // Old items without user_id have no linked reporter
            return;
        }

        TextView textName =
                findViewById(R.id.textReporterName);

        TextView textUsername =
                findViewById(R.id.textReporterUsername);

        TextView textPhone =
                findViewById(R.id.textReporterPhone);

        LinearLayout rowActions =
                findViewById(R.id.rowContactActions);

        Button btnCall =
                findViewById(R.id.btnCallUser);

        Button btnMessage =
                findViewById(R.id.btnMessageUser);

        // Always show reporter name and username
        String fullName =
                reporter.firstName + " " + reporter.lastName;

        textName.setText(fullName);
        textUsername.setText("@" + reporter.username);

        sectionReporter.setVisibility(View.VISIBLE);


// SEE PROFILE BUTTON
        Button btnSeeProfile =
                findViewById(R.id.btnSeeProfile);

        if (reporterUserId > 0) {

            btnSeeProfile.setVisibility(View.VISIBLE);

            btnSeeProfile.setOnClickListener(v -> {

                Intent intent = new Intent(
                        DetailsActivity.this,
                        PublicProfileActivity.class
                );

                intent.putExtra(
                        "profile_user_id",
                        reporterUserId
                );

                startActivity(intent);
            });

        } else {

            btnSeeProfile.setVisibility(View.GONE);
        }

        String phoneNumber = reporter.publicPhone;

        // Privacy rule
        if (phoneNumber == null ||
                phoneNumber.trim().isEmpty()) {

            textPhone.setVisibility(View.GONE);
            rowActions.setVisibility(View.GONE);

            btnCall.setOnClickListener(null);
            btnMessage.setOnClickListener(null);

            return;
        }

        // Phone sharing is enabled
        textPhone.setText(phoneNumber);
        textPhone.setVisibility(View.VISIBLE);
        rowActions.setVisibility(View.VISIBLE);

        // CALL BUTTON
        btnCall.setOnClickListener(v -> {
            openPhoneDialer(phoneNumber);
        });

        // MESSAGE BUTTON
        final String reportedItemName =
                itemName == null ? "an item" : itemName;

        btnMessage.setOnClickListener(v -> {
            openSmsApp(phoneNumber, reportedItemName);
        });
    }


    // OPEN PHONE DIALER
    private void openPhoneDialer(String phoneNumber) {

        Intent intent = new Intent(
                Intent.ACTION_DIAL,
                Uri.fromParts("tel", phoneNumber, null)
        );

        try {
            startActivity(intent);

        } catch (ActivityNotFoundException |
                 SecurityException e) {

            Toast.makeText(
                    this,
                    "No phone app available.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    // OPEN SMS APPLICATION
    private void openSmsApp(
            String phoneNumber,
            String itemName) {

        Intent intent = new Intent(
                Intent.ACTION_SENDTO,
                Uri.fromParts("smsto", phoneNumber, null)
        );

        String message =
                "Hello! I saw your report for \"" +
                        itemName +
                        "\" on FoundIt. I would like to contact you.";

        intent.putExtra("sms_body", message);

        try {
            startActivity(intent);

        } catch (ActivityNotFoundException |
                 SecurityException e) {

            Toast.makeText(
                    this,
                    "No SMS app available.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }




    @Override
    protected void onResume() {
        super.onResume();

        showReporterContact();
        refreshReturnedState();
        refreshFavoriteHeart();
    }



    // Display the current returned state
    private void refreshReturnedState() {

        Button btnMarkReturned =
                findViewById(R.id.btnMarkReturned);

        TextView textReturnedStatus =
                findViewById(R.id.textReturnedStatus);

        // Hide controls by default
        btnMarkReturned.setVisibility(View.GONE);
        textReturnedStatus.setVisibility(View.GONE);

        String itemIdText =
                getIntent().getStringExtra("item_id");

        if (itemIdText == null) {
            return;
        }

        long itemId;

        try {
            itemId = Long.parseLong(itemIdText);
        } catch (NumberFormatException e) {
            // Example items do not have SQLite IDs
            return;
        }

        long currentUserId = getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).getLong("logged_in_user_id", -1);

        long itemOwnerId;
        boolean isReturned;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            itemOwnerId =
                    database.getItemOwnerId(itemIdText);

            isReturned =
                    database.isItemReturned(itemIdText);
        }

        if (itemOwnerId <= 0) {
            return;
        }

        // Show returned status
        if (isReturned) {

            textReturnedStatus.setText(
                    "✓ Successfully Returned"
            );

            textReturnedStatus.setVisibility(View.VISIBLE);
        }

        // Only the author may change the state
        if (currentUserId != itemOwnerId) {
            return;
        }

        btnMarkReturned.setVisibility(View.VISIBLE);

        if (isReturned) {

            btnMarkReturned.setText("REOPEN POST");

        } else {

            btnMarkReturned.setText("MARK AS RETURNED");
        }

        btnMarkReturned.setOnClickListener(v -> {

            confirmReturnChange(
                    itemId,
                    !isReturned
            );
        });
    }


    // Confirm before changing the item state
    private void confirmReturnChange(
            long itemId,
            boolean markAsReturned) {

        String title = markAsReturned
                ? "Mark as returned?"
                : "Reopen this post?";

        String message = markAsReturned
                ? "Has this item been successfully returned to its owner?"
                : "This post will become active again.";

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton(
                        markAsReturned ? "CONFIRM" : "REOPEN",
                        (dialog, which) -> {

                            long currentUserId =
                                    getSharedPreferences(
                                            "FoundItSession",
                                            MODE_PRIVATE
                                    ).getLong(
                                            "logged_in_user_id",
                                            -1
                                    );

                            boolean updated;

                            try (DatabaseHelper database =
                                         new DatabaseHelper(this)) {

                                updated =
                                        database.setOwnedItemReturned(
                                                itemId,
                                                currentUserId,
                                                markAsReturned
                                        );
                            }

                            if (updated) {

                                Toast.makeText(
                                        this,
                                        markAsReturned
                                                ? "Item successfully returned!"
                                                : "Post reopened successfully!",
                                        Toast.LENGTH_SHORT
                                ).show();

                                refreshReturnedState();

                            } else {

                                Toast.makeText(
                                        this,
                                        "Could not update post.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                )
                .show();
    }


    private void refreshFavoriteHeart() {

        TextView btnFavorite =
                findViewById(R.id.btnFavoriteItem);

        btnFavorite.setVisibility(View.GONE);

        String itemIdText =
                getIntent().getStringExtra("item_id");

        long currentUserId = getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).getLong("logged_in_user_id", -1);

        if (currentUserId <= 0 || itemIdText == null) {
            return;
        }

        long itemId;

        try {
            itemId = Long.parseLong(itemIdText);
        } catch (NumberFormatException e) {
            // Example items are not stored in SQLite
            return;
        }

        boolean isFavorite;
        long postedAt;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            postedAt = database.getItemPostedAt(itemIdText);

            isFavorite = database.isItemFavorite(
                    currentUserId,
                    itemId
            );
        }

        // Do not show heart for missing database records
        if (postedAt <= 0) {
            return;
        }

        btnFavorite.setVisibility(View.VISIBLE);

        // Filled heart = saved, outline heart = not saved
        btnFavorite.setText(isFavorite ? "♥" : "♡");

        btnFavorite.setTextColor(
                Color.parseColor(
                        isFavorite ? "#B54E5B" : "#5C4033"
                )
        );

        btnFavorite.setContentDescription(
                isFavorite
                        ? "Remove from Favorites"
                        : "Add to Favorites"
        );

        btnFavorite.setOnClickListener(v -> {

            boolean success;

            try (DatabaseHelper database =
                         new DatabaseHelper(this)) {

                success = database.setItemFavorite(
                        currentUserId,
                        itemId,
                        !isFavorite
                );
            }

            if (success) {

                Toast.makeText(
                        this,
                        isFavorite
                                ? "Removed from Favorites"
                                : "Added to Favorites!",
                        Toast.LENGTH_SHORT
                ).show();

                refreshFavoriteHeart();

            } else {

                Toast.makeText(
                        this,
                        "Could not update Favorites.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }


}

