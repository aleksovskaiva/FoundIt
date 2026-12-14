package com.example.founditapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText editLoginIdentifier;
    private EditText editPassword;

    private Button btnLogin;
    private Button btnRegister;

    private static final String PREFS_NAME =
            "FoundItSession";

    private static final String KEY_USER_ID =
            "logged_in_user_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        editLoginIdentifier =
                findViewById(R.id.editLoginIdentifier);

        editPassword =
                findViewById(R.id.editPassword);

        btnLogin =
                findViewById(R.id.btnLogin);

        btnRegister =
                findViewById(R.id.btnRegister);

        btnLogin.setOnClickListener(
                v -> loginUser()
        );

        btnRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);
        });
    }

    private void loginUser() {

        String usernameOrEmail =
                editLoginIdentifier.getText()
                        .toString().trim();

        String password =
                editPassword.getText().toString();

        if (usernameOrEmail.isEmpty()) {

            editLoginIdentifier.setError(
                    "Enter your username or email"
            );

            editLoginIdentifier.requestFocus();
            return;
        }

        if (password.isEmpty()) {

            editPassword.setError(
                    "Enter your password"
            );

            editPassword.requestFocus();
            return;
        }

        // Prevent multiple login attempts at once
        btnLogin.setEnabled(false);

        // Check the database in a background thread
        new Thread(() -> {

            long authenticatedUserId = -1;
            boolean databaseError = false;

            try (DatabaseHelper database =
                         new DatabaseHelper(
                                 getApplicationContext()
                         )) {

                authenticatedUserId =
                        database.authenticateUser(
                                usernameOrEmail,
                                password
                        );

            } catch (Exception e) {

                databaseError = true;

                Log.e(
                        "LoginActivity",
                        "Login database error",
                        e
                );
            }

            final long userId = authenticatedUserId;
            final boolean error = databaseError;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                btnLogin.setEnabled(true);

                if (error) {

                    Toast.makeText(
                            this,
                            "Unable to log in. Please try again.",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                if (userId > 0) {

                    // Remember the logged-in user
                    SharedPreferences preferences =
                            getSharedPreferences(
                                    PREFS_NAME,
                                    MODE_PRIVATE
                            );

                    preferences.edit()
                            .putLong(KEY_USER_ID, userId)
                            .apply();

                    Toast.makeText(
                            this,
                            "Login successful!",
                            Toast.LENGTH_SHORT
                    ).show();

                    openMainActivity();

                } else {

                    Toast.makeText(
                            this,
                            "Incorrect username/email or password",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

        }).start();
    }

    private void openMainActivity() {

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
