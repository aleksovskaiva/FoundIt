
package com.example.founditapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.CheckBox;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {

    private EditText editFirstName, editLastName, editPhone;
    private TextView textUsername, textEmail;
    private ImageView imageAvatar;
    private CheckBox checkSharePhone;

    private long currentUserId = -1;
    private String selectedAvatarUri = null;

    private final ActivityResultLauncher<String[]> photoPicker =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri == null) {
                            return;
                        }

                        try {
                            getContentResolver()
                                    .takePersistableUriPermission(
                                            uri,
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    );
                        } catch (SecurityException e) {
                            Toast.makeText(
                                    this,
                                    "Could not keep access to this photo.",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        selectedAvatarUri = uri.toString();
                        imageAvatar.setImageURI(uri);
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_profile);

        SharedPreferences preferences =
                getSharedPreferences(
                        "FoundItSession",
                        MODE_PRIVATE
                );

        currentUserId = preferences.getLong(
                "logged_in_user_id",
                -1
        );

        if (currentUserId <= 0) {
            openLogin();
            return;
        }

        editFirstName =
                findViewById(R.id.editProfileFirstName);

        editLastName =
                findViewById(R.id.editProfileLastName);

        editPhone =
                findViewById(R.id.editProfilePhone);

        textUsername =
                findViewById(R.id.textProfileUsername);

        textEmail =
                findViewById(R.id.textProfileEmail);

        imageAvatar =
                findViewById(R.id.imageProfileAvatar);

        checkSharePhone =
                findViewById(R.id.checkSharePhone);

        TextView btnBack =
                findViewById(R.id.btnProfileBack);

        Button btnPhoto =
                findViewById(R.id.btnChooseProfilePhoto);

        Button btnSave =
                findViewById(R.id.btnSaveProfile);

        Button btnLogout =
                findViewById(R.id.btnLogout);


        Button btnMyPosts =
                findViewById(R.id.btnMyPosts);



        Button btnMyFavorites =
                findViewById(R.id.btnMyFavorites);

        btnMyFavorites.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ProfileActivity.this,
                    FavoritesActivity.class
            );

            startActivity(intent);
        });

        btnBack.setOnClickListener(v -> finish());

        btnPhoto.setOnClickListener(v ->
                photoPicker.launch(
                        new String[]{"image/*"}
                )
        );

// EMAIL PRIVACY
        CheckBox checkShareEmail =
                findViewById(R.id.checkShareEmail);

        long emailUserId = getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).getLong("logged_in_user_id", -1);

        if (emailUserId > 0) {

            // Load saved preference
            try (DatabaseHelper database =
                         new DatabaseHelper(this)) {

                checkShareEmail.setChecked(
                        database.isUserEmailPublic(emailUserId)
                );
            }

            // Save immediately when checkbox changes
            checkShareEmail.setOnCheckedChangeListener(
                    (buttonView, isChecked) -> {

                        int updated;

                        try (DatabaseHelper database =
                                     new DatabaseHelper(this)) {

                            updated = database.setUserEmailPublic(
                                    emailUserId,
                                    isChecked
                            );
                        }

                        if (updated > 0) {

                            Toast.makeText(
                                    this,
                                    isChecked
                                            ? "Email sharing enabled"
                                            : "Email sharing disabled",
                                    Toast.LENGTH_SHORT
                            ).show();

                        } else {

                            Toast.makeText(
                                    this,
                                    "Could not update email privacy.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            // Restore the stored value on failure
                            checkShareEmail.setOnCheckedChangeListener(
                                    null
                            );

                            try (DatabaseHelper database =
                                         new DatabaseHelper(this)) {

                                checkShareEmail.setChecked(
                                        database.isUserEmailPublic(
                                                emailUserId
                                        )
                                );
                            }

                            // Listener is restored below by reopening
                            // the profile after a failed database update
                            checkShareEmail.setEnabled(false);
                        }
                    }
            );

        } else {
            checkShareEmail.setEnabled(false);
        }

        btnSave.setOnClickListener(v -> saveProfile());

        btnLogout.setOnClickListener(v -> logout());


        btnMyPosts.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ProfileActivity.this,
                    UserPostsActivity.class
            );

            startActivity(intent);
        });

        loadProfile();
    }

    private void loadProfile() {

        DatabaseHelper.UserProfile user;

        try (DatabaseHelper db =
                     new DatabaseHelper(this)) {

            user = db.getUserProfile(currentUserId);
        }

        if (user == null) {
            Toast.makeText(
                    this,
                    "User not found",
                    Toast.LENGTH_SHORT
            ).show();

            logout();
            return;
        }

        editFirstName.setText(user.firstName);
        editLastName.setText(user.lastName);
        textUsername.setText("@" + user.username);
        textEmail.setText(user.email);

        editPhone.setText(
                user.phone == null ? "" : user.phone
        );

        checkSharePhone.setChecked(user.sharePhone);

        selectedAvatarUri = user.avatarUri;

        if (selectedAvatarUri != null
                && !selectedAvatarUri.isEmpty()) {

            try {
                imageAvatar.setImageURI(
                        Uri.parse(selectedAvatarUri)
                );
            } catch (Exception e) {
                imageAvatar.setImageResource(
                        android.R.drawable.ic_menu_camera
                );
            }
        }
    }

    private void saveProfile() {

        String firstName =
                editFirstName.getText()
                        .toString().trim();

        String lastName =
                editLastName.getText()
                        .toString().trim();

        String phone =
                editPhone.getText()
                        .toString().trim();

        if (firstName.isEmpty()) {
            editFirstName.setError("Enter first name");
            return;
        }

        if (lastName.isEmpty()) {
            editLastName.setError("Enter last name");
            return;
        }

        boolean sharePhone =
                checkSharePhone.isChecked();

        int updatedRows;

        try (DatabaseHelper db =
                     new DatabaseHelper(this)) {

            updatedRows = db.updateUserProfile(
                    currentUserId,
                    firstName,
                    lastName,
                    phone,
                    selectedAvatarUri,
                    sharePhone
            );
        }

        if (updatedRows > 0) {

            Toast.makeText(
                    this,
                    "Profile updated successfully!",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            Toast.makeText(
                    this,
                    "Could not save profile.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void logout() {

        getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).edit()
                .remove("logged_in_user_id")
                .apply();

        openLogin();
    }

    private void openLogin() {

        Intent intent = new Intent(
                this,
                LoginActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}

