package com.example.founditapp;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class RegisterActivity extends AppCompatActivity {

    private EditText editFirstName;
    private EditText editLastName;
    private EditText editUsername;
    private EditText editEmail;
    private EditText editPassword;
    private EditText editConfirmPassword;

    private Button btnCreateAccount;
    private Button btnBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_register);

        // Connect Java with XML
        editFirstName =
                findViewById(R.id.editFirstName);

        editLastName =
                findViewById(R.id.editLastName);

        editUsername =
                findViewById(R.id.editUsername);

        editEmail =
                findViewById(R.id.editEmail);

        editPassword =
                findViewById(R.id.editPassword);

        editConfirmPassword =
                findViewById(R.id.editConfirmPassword);

        btnCreateAccount =
                findViewById(R.id.btnCreateAccount);

        btnBackToLogin =
                findViewById(R.id.btnBackToLogin);

        btnCreateAccount.setOnClickListener(
                v -> registerUser()
        );

        btnBackToLogin.setOnClickListener(
                v -> finish()
        );
    }

    private void registerUser() {

        // Read all fields
        String firstName =
                editFirstName.getText().toString().trim();

        String lastName =
                editLastName.getText().toString().trim();

        String username =
                editUsername.getText().toString().trim();

        String email =
                editEmail.getText().toString()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        String password =
                editPassword.getText().toString();

        String confirmPassword =
                editConfirmPassword.getText().toString();

        // Validate required fields
        if (firstName.isEmpty()) {
            editFirstName.setError("Enter your first name");
            editFirstName.requestFocus();
            return;
        }

        if (lastName.isEmpty()) {
            editLastName.setError("Enter your last name");
            editLastName.requestFocus();
            return;
        }

        // Username: 3-20 letters, digits or underscores
        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            editUsername.setError(
                    "Use 3-20 letters, numbers or _"
            );
            editUsername.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("Enter a valid email");
            editEmail.requestFocus();
            return;
        }

        if (password.length() < 8) {
            editPassword.setError(
                    "Password must have at least 8 characters"
            );
            editPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            editConfirmPassword.setError(
                    "Passwords do not match"
            );
            editConfirmPassword.requestFocus();
            return;
        }

        // Prevent repeated submissions
        btnCreateAccount.setEnabled(false);

        // Hashing and SQLite run off the main UI thread
        new Thread(() -> {

            try {

                DatabaseHelper.PasswordHashResult securePassword =
                        DatabaseHelper.hashPassword(password);

                long userId;

                try (DatabaseHelper database =
                             new DatabaseHelper(this)) {

                    userId = database.insertUser(
                            firstName,
                            lastName,
                            username,
                            email,
                            securePassword.salt,
                            securePassword.hash
                    );
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnCreateAccount.setEnabled(true);

                    if (userId != -1) {

                        Toast.makeText(
                                this,
                                "Account created successfully!",
                                Toast.LENGTH_LONG
                        ).show();

                        // Return to LoginActivity
                        finish();

                    } else {

                        Toast.makeText(
                                this,
                                "Username or email already exists, "
                                        + "or account could not be saved.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (Exception e) {

                Log.e(
                        "RegisterActivity",
                        "Registration failed",
                        e
                );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnCreateAccount.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Registration failed. Please try again.",
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

        }).start();
    }
}
