package com.example.founditapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import android.app.DatePickerDialog;
import java.util.Calendar;
import java.text.SimpleDateFormat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import android.graphics.Bitmap;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;


public class ReportItemActivity extends AppCompatActivity {

    private ImageView imagePreview;
    private Uri selectedPhotoUri;

    private long editingItemId = -1;//-1 koga se dodava objava a >0 koga se izmenuva postojna


    // Open camera and receive a small Bitmap photo
    private final ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.TakePicturePreview(),
                    bitmap -> {

                        if (bitmap == null) {
                            return;
                        }

                        try {
                            // Create a photo file
                            File photoFile = new File(
                                    getFilesDir(),
                                    "photo_" + System.currentTimeMillis() + ".jpg"
                            );

                            // Save Bitmap as JPEG
                            try (FileOutputStream output =
                                         new FileOutputStream(photoFile)) {

                                boolean saved = bitmap.compress(
                                        Bitmap.CompressFormat.JPEG,
                                        90,
                                        output
                                );

                                if (!saved) {
                                    throw new IOException("JPEG save failed");
                                }
                            }

                            // Remember the saved photo location
                            selectedPhotoUri = Uri.fromFile(photoFile);

                            // Show photo in the existing ImageView
                            imagePreview.setImageURI(selectedPhotoUri);

                            imagePreview.setScaleType(
                                    ImageView.ScaleType.CENTER_CROP
                            );

                        } catch (IOException e) {

                            Toast.makeText(
                                    this,
                                    "Could not save photo",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

    // Opens the phone's document/photo picker
    private final ActivityResultLauncher<String[]> photoPicker =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri != null) {
                            selectedPhotoUri = uri;

                            try {
                                getContentResolver()
                                        .takePersistableUriPermission(
                                                uri,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        );
                            } catch (SecurityException ignored) {
                                // The preview can still work
                            }

                            imagePreview.setImageURI(uri);
                            imagePreview.setScaleType(
                                    ImageView.ScaleType.CENTER_CROP
                            );
                        }
                    }
            );



    private Double selectedLatitude = null;
    private Double selectedLongitude = null;

    // Date selected by the user
    private Calendar selectedEventDate =
            Calendar.getInstance();


    private final ActivityResultLauncher<Intent> mapPicker =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {

                            Intent data = result.getData();

                            if (!data.hasExtra("latitude") ||
                                    !data.hasExtra("longitude")) {
                                return;
                            }


                            selectedLatitude =
                                    data.getDoubleExtra("latitude", 0);

                            selectedLongitude =
                                    data.getDoubleExtra("longitude", 0);

// Update map pin information without changing location text
                            updateMapPinStatus();

                        }
                    }
            );
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_report_item);
        Button btnPickOnMap =
                findViewById(R.id.btnPickOnMap);

        Button btnClearMapPin =
                findViewById(R.id.btnClearMapPin);

        btnClearMapPin.setOnClickListener(v -> {

            selectedLatitude = null;
            selectedLongitude = null;

            updateMapPinStatus();
        });


        btnPickOnMap.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    LocationPickerActivity.class
            );

            mapPicker.launch(intent);
        });
        TextView title =
                findViewById(R.id.textReportTitle);

        RadioGroup groupReportType =
                findViewById(R.id.groupReportType);


        TextView textEventDateLabel =
                findViewById(R.id.textEventDateLabel);

        TextView textEventDate =
                findViewById(R.id.textEventDate);


        imagePreview =
                findViewById(R.id.imagePreview);

        EditText editName =
                findViewById(R.id.editItemName);

        EditText editCategory =
                findViewById(R.id.editItemCategory);

        EditText editDescription =
                findViewById(R.id.editItemDescription);

        EditText editLocation =
                findViewById(R.id.editItemLocation);

        Button btnAddPhoto =
                findViewById(R.id.btnAddPhoto);


        Button btnTakePicture =
                findViewById(R.id.btnTakePicture);


        Button btnSaveItem =
                findViewById(R.id.btnSaveItem);

        Button btnBack =
                findViewById(R.id.btnBack);

        // Receive LOST or FOUND from HomeFragment
        String reportType =
                getIntent().getStringExtra("report_type");

        if ("FOUND".equals(reportType)) {
            title.setText("Report Found Item");
            groupReportType.check(R.id.radioFound);
        } else {
            title.setText("Report Lost Item");
            groupReportType.check(R.id.radioLost);
        }

// Date format displayed to the user
        SimpleDateFormat dateFormatter =
                new SimpleDateFormat(
                        "dd MMMM yyyy",
                        Locale.ENGLISH
                );

// Show today's date initially
        textEventDate.setText(
                dateFormatter.format(
                        selectedEventDate.getTime()
                )
        );

// Set label depending on LOST or FOUND
        textEventDateLabel.setText(
                groupReportType.getCheckedRadioButtonId()
                        == R.id.radioFound
                        ? "Date Found"
                        : "Date Lost"
        );

// Update label when report type changes
        groupReportType.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    if (checkedId == R.id.radioFound) {
                        textEventDateLabel.setText("Date Found");
                    } else {
                        textEventDateLabel.setText("Date Lost");
                    }
                }
        );

// Open calendar when date is clicked
        textEventDate.setOnClickListener(v -> {

            int year =
                    selectedEventDate.get(Calendar.YEAR);

            int month =
                    selectedEventDate.get(Calendar.MONTH);

            int day =
                    selectedEventDate.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePicker =
                    new DatePickerDialog(
                            this,
                            (view, selectedYear,
                             selectedMonth, selectedDay) -> {

                                // Remember selected date
                                selectedEventDate.set(
                                        selectedYear,
                                        selectedMonth,
                                        selectedDay
                                );

                                // Display selected date
                                textEventDate.setText(
                                        dateFormatter.format(
                                                selectedEventDate.getTime()
                                        )
                                );
                            },
                            year,
                            month,
                            day
                    );

            // Do not allow dates in the future
            datePicker.getDatePicker().setMaxDate(
                    System.currentTimeMillis()
            );

            datePicker.show();
        });



// Check if Report Item was opened in EDIT mode
        editingItemId = getIntent().getLongExtra(
                "edit_item_id",
                -1
        );

        if (editingItemId > 0) {

            long currentUserId = getSharedPreferences(
                    "FoundItSession",
                    MODE_PRIVATE
            ).getLong("logged_in_user_id", -1);

            DatabaseHelper.ItemEditData item;

            try (DatabaseHelper database =
                         new DatabaseHelper(this)) {

                item = database.getOwnedItemForEdit(
                        editingItemId,
                        currentUserId
                );
            }

// Restore the original Lost/Found date when editing
            if (editingItemId > 0) {

                long savedEventDate;

                try (DatabaseHelper database =
                             new DatabaseHelper(this)) {

                    savedEventDate = database.getItemEventDate(
                            String.valueOf(editingItemId)
                    );
                }

                if (savedEventDate > 0) {

                    selectedEventDate.setTimeInMillis(savedEventDate);

                    textEventDate.setText(
                            dateFormatter.format(
                                    selectedEventDate.getTime()
                            )
                    );
                }
            }


            // Do not allow editing someone else's post
            if (item == null) {

                Toast.makeText(
                        this,
                        "You cannot edit this post.",
                        Toast.LENGTH_SHORT
                ).show();

                finish();
                return;
            }

            // Change title and save button
            title.setText("Edit Post");
            btnSaveItem.setText("SAVE CHANGES");

            // Fill the existing form
            editName.setText(item.name);
            editCategory.setText(item.category);
            editDescription.setText(item.description);
            editLocation.setText(item.location);

            // Restore LOST / FOUND status
            if ("FOUND".equals(item.status)) {
                groupReportType.check(R.id.radioFound);
            } else {
                groupReportType.check(R.id.radioLost);
            }

            // Restore saved photo
            if (item.photoUri != null
                    && !item.photoUri.isEmpty()) {

                selectedPhotoUri = Uri.parse(item.photoUri);

                imagePreview.setImageURI(selectedPhotoUri);

                imagePreview.setScaleType(
                        ImageView.ScaleType.CENTER_CROP
                );
            }

            // Restore saved map coordinates
            selectedLatitude = item.latitude;
            selectedLongitude = item.longitude;
            updateMapPinStatus();

        }


        // Choose a real image from the device
        btnAddPhoto.setOnClickListener(v ->
                photoPicker.launch(new String[]{"image/*"})
        );


// Open the camera when TAKE PICTURE is clicked
        btnTakePicture.setOnClickListener(v -> {
            cameraLauncher.launch(null);
        });





        btnSaveItem.setOnClickListener(v -> {

            // 1. Read the information from the form
            String name =
                    editName.getText().toString().trim();

            String category =
                    editCategory.getText().toString().trim();

            String description =
                    editDescription.getText().toString().trim();

            String location =
                    editLocation.getText().toString().trim();


            // 2. Check that all text fields are completed
            if (name.isEmpty() ||
                    category.isEmpty() ||
                    description.isEmpty() ||
                    location.isEmpty()) {

                Toast.makeText(
                        this,
                        "Please complete all text fields.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }


            // 3. Check whether the report is LOST or FOUND
            String type =
                    groupReportType.getCheckedRadioButtonId()
                            == R.id.radioFound
                            ? "FOUND" : "LOST";


            // 4. Get the selected photo URI
            String photoUri =
                    selectedPhotoUri == null
                            ? null
                            : selectedPhotoUri.toString();



            Double latitudeToSave = selectedLatitude;
            Double longitudeToSave = selectedLongitude;



            // Get the currently logged-in user's ID
            long loggedInUserId = getSharedPreferences(
                    "FoundItSession",
                    MODE_PRIVATE
            ).getLong("logged_in_user_id", -1);

// Check if a user is logged in
            if (loggedInUserId <= 0) {
                Toast.makeText(
                        this,
                        "Please log in before reporting an item.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }
            // 6. Save the item to SQLite
            try (DatabaseHelper database =
                         new DatabaseHelper(this)) {



// Save selected Lost/Found date
                Calendar eventCalendar =
                        (Calendar) selectedEventDate.clone();

                eventCalendar.set(Calendar.HOUR_OF_DAY, 12);
                eventCalendar.set(Calendar.MINUTE, 0);
                eventCalendar.set(Calendar.SECOND, 0);
                eventCalendar.set(Calendar.MILLISECOND, 0);

                long eventDateMillis =
                        eventCalendar.getTimeInMillis();


                boolean saved;

                if (editingItemId > 0) {

                    // EDIT existing post
                    int updatedRows = database.updateOwnedItem(
                            editingItemId,
                            loggedInUserId,
                            name,
                            category,
                            description,
                            location,
                            type,
                            photoUri,
                            latitudeToSave,
                            longitudeToSave
                    );

                    saved = updatedRows > 0;

                    if (saved) {
                        saved = database.setOwnedItemEventDate(
                                editingItemId,
                                loggedInUserId,
                                eventDateMillis
                        ) > 0;
                    }


                } else {

                    // CREATE new post
                    long insertedId = database.insertItem(
                            name,
                            category,
                            description,
                            location,
                            type,
                            photoUri,
                            latitudeToSave,
                            longitudeToSave,
                            loggedInUserId
                    );

                    saved = insertedId != -1;

                    if (saved) {
                        saved = database.setOwnedItemEventDate(
                                insertedId,
                                loggedInUserId,
                                eventDateMillis
                        ) > 0;
                    }

                }




                // 7. Check whether saving was successful
                if (saved) {

                    Toast.makeText(
                            this,

                            editingItemId > 0
                                    ? "Post updated successfully!"
                                    : "Item saved successfully!",

                            Toast.LENGTH_SHORT
                    ).show();

                    finish();

                } else {

                    Toast.makeText(
                            this,
                            "Could not save item.",
                            Toast.LENGTH_SHORT
                    ).show();
                }

            } catch (Exception e) {

                Toast.makeText(
                        this,
                        "Could not save item.",
                        Toast.LENGTH_SHORT
                ).show();
            }

        });



        btnBack.setOnClickListener(v -> finish());
    }


    private void updateMapPinStatus() {

        TextView textMapPinStatus =
                findViewById(R.id.textMapPinStatus);

        Button btnClearMapPin =
                findViewById(R.id.btnClearMapPin);

        if (selectedLatitude != null &&
                selectedLongitude != null) {

            String pinText = String.format(
                    Locale.US,
                    "Map pin selected: %.5f, %.5f",
                    selectedLatitude,
                    selectedLongitude
            );

            textMapPinStatus.setText(pinText);

            btnClearMapPin.setVisibility(View.VISIBLE);

        } else {

            textMapPinStatus.setText(
                    "No map pin selected (optional)"
            );

            btnClearMapPin.setVisibility(View.GONE);
        }
    }

}

