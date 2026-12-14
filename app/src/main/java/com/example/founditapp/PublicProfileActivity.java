
package com.example.founditapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class PublicProfileActivity extends AppCompatActivity {

    private ImageView imageAvatar;
    private TextView textFullName;
    private TextView textUsername;
    private TextView textEmail;
    private TextView textPhone;

    private LinearLayout layoutPhone;

    private Button btnCall;
    private Button btnSendEmail;

    // ID of the user whose profile is being viewed
    private long profileUserId;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_public_profile);

        // Get ID of the selected user
        profileUserId = getIntent().getLongExtra(
                "profile_user_id",
                -1
        );

        if (profileUserId <= 0) {

            Toast.makeText(
                    this,
                    "Invalid user",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }


        // Connect XML components
        imageAvatar =
                findViewById(R.id.imagePublicAvatar);

        textFullName =
                findViewById(R.id.textPublicFullName);

        textUsername =
                findViewById(R.id.textPublicUsername);

        textEmail =
                findViewById(R.id.textPublicEmail);

        textPhone =
                findViewById(R.id.textPublicPhone);

        layoutPhone =
                findViewById(R.id.layoutPublicPhone);

        btnCall =
                findViewById(R.id.btnPublicCall);

        btnSendEmail =
                findViewById(R.id.btnSendEmail);

        TextView btnBack =
                findViewById(R.id.btnPublicProfileBack);

        btnBack.setOnClickListener(v -> finish());


        // SEE POSTS BUTTON
        Button btnSeeUserPosts =
                findViewById(R.id.btnSeeUserPosts);

        btnSeeUserPosts.setOnClickListener(v -> {

            Intent intent = new Intent(
                    PublicProfileActivity.this,
                    UserPostsActivity.class
            );

            intent.putExtra(
                    "posts_user_id",
                    profileUserId
            );

            startActivity(intent);
        });


        // Read profile information from SQLite
        DatabaseHelper.UserProfile user;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            user = database.getUserProfile(profileUserId);
        }

        if (user == null) {

            Toast.makeText(
                    this,
                    "User not found",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }


        // SHOW NAME AND USERNAME
        textFullName.setText(
                user.firstName + " " + user.lastName
        );

        textUsername.setText("@" + user.username);


        // SHOW PROFILE PHOTO
        if (user.avatarUri != null
                && !user.avatarUri.isEmpty()) {

            try {

                imageAvatar.setImageURI(
                        Uri.parse(user.avatarUri)
                );

            } catch (Exception e) {

                imageAvatar.setImageResource(
                        android.R.drawable.ic_menu_myplaces
                );
            }
        }


        // PHONE PRIVACY
        // Show phone only if sharing is enabled
        if (user.sharePhone
                && user.phone != null
                && !user.phone.trim().isEmpty()) {

            layoutPhone.setVisibility(View.VISIBLE);

            textPhone.setText(user.phone);

            btnCall.setOnClickListener(v -> {

                Intent intent = new Intent(
                        Intent.ACTION_DIAL
                );

                intent.setData(
                        Uri.fromParts(
                                "tel",
                                user.phone,
                                null
                        )
                );

                startActivity(intent);
            });

        } else {

            layoutPhone.setVisibility(View.GONE);
        }


        // EMAIL PRIVACY
        // Email visibility is handled separately.
        // It is refreshed in onResume().
        textEmail.setVisibility(View.GONE);
        btnSendEmail.setVisibility(View.GONE);
    }


    // CHECK WHETHER EMAIL IS PUBLIC
    private void refreshEmailPrivacy() {

        // Hide email and button by default
        textEmail.setVisibility(View.GONE);
        btnSendEmail.setVisibility(View.GONE);
        btnSendEmail.setOnClickListener(null);

        boolean emailAllowed;
        DatabaseHelper.UserProfile user;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            emailAllowed =
                    database.isUserEmailPublic(profileUserId);

            user = database.getUserProfile(profileUserId);
        }


        // Do not show email without permission
        if (!emailAllowed || user == null) {
            return;
        }

        if (user.email == null
                || user.email.trim().isEmpty()) {
            return;
        }


        // Email sharing is enabled
        textEmail.setText(user.email);

        textEmail.setVisibility(View.VISIBLE);
        btnSendEmail.setVisibility(View.VISIBLE);


        // SEND EMAIL BUTTON
        btnSendEmail.setOnClickListener(v -> {

            // Recheck permission before sending
            openEmailIfAllowed();
        });
    }


    // OPEN EMAIL APP ONLY IF PERMISSION IS ENABLED
    private void openEmailIfAllowed() {

        boolean emailAllowed;
        DatabaseHelper.UserProfile user;

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            emailAllowed =
                    database.isUserEmailPublic(profileUserId);

            user = database.getUserProfile(profileUserId);
        }


        // Privacy check
        if (!emailAllowed
                || user == null
                || user.email == null
                || user.email.trim().isEmpty()) {

            textEmail.setVisibility(View.GONE);
            btnSendEmail.setVisibility(View.GONE);

            Toast.makeText(
                    this,
                    "Email is not publicly available.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        // Open email application
        Intent emailIntent = new Intent(
                Intent.ACTION_SENDTO
        );

        emailIntent.setData(
                Uri.fromParts(
                        "mailto",
                        user.email.trim(),
                        null
                )
        );

        emailIntent.putExtra(
                Intent.EXTRA_SUBJECT,
                "FoundIt - Contact"
        );

        emailIntent.putExtra(
                Intent.EXTRA_TEXT,
                "Hello! I found your profile on FoundIt."
        );


        try {

            startActivity(emailIntent);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(
                    this,
                    "No email app available.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    // REFRESH PRIVACY WHEN RETURNING TO PROFILE
    @Override
    protected void onResume() {
        super.onResume();

        if (profileUserId > 0
                && textEmail != null
                && btnSendEmail != null) {

            refreshEmailPrivacy();
        }
    }
}
