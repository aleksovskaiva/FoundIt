
package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class SearchUsersActivity extends AppCompatActivity {

    private EditText editSearch;
    private TextView textEmpty;

    private final ArrayList<DatabaseHelper.UserSearchResult>
            users = new ArrayList<>();

    private ArrayAdapter<DatabaseHelper.UserSearchResult>
            adapter;

    private long loggedInUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_search_users);

        loggedInUserId = getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).getLong("logged_in_user_id", -1);

        if (loggedInUserId <= 0) {
            Toast.makeText(
                    this,
                    "Please log in first.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        TextView btnBack =
                findViewById(R.id.btnSearchUsersBack);

        editSearch =
                findViewById(R.id.editSearchUsername);

        textEmpty =
                findViewById(R.id.textSearchUsersEmpty);

        ListView listUsers =
                findViewById(R.id.listSearchUsers);

        btnBack.setOnClickListener(v -> finish());

        // Display username and full name on two lines
        adapter = new ArrayAdapter<
                DatabaseHelper.UserSearchResult>(
                this,
                android.R.layout.simple_list_item_2,
                users
        ) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent) {

                View row = convertView;

                if (row == null) {
                    row = getLayoutInflater().inflate(
                            android.R.layout.simple_list_item_2,
                            parent,
                            false
                    );
                }

                DatabaseHelper.UserSearchResult user =
                        getItem(position);

                TextView username = row.findViewById(
                        android.R.id.text1
                );

                TextView fullName = row.findViewById(
                        android.R.id.text2
                );

                if (user != null) {
                    username.setText("@" + user.username);
                    fullName.setText(user.fullName);
                }

                username.setTextColor(0xFF5C4033);
                fullName.setTextColor(0xFF84756C);

                return row;
            }
        };

        listUsers.setAdapter(adapter);

        // Open selected user's Public Profile
        listUsers.setOnItemClickListener(
                (parent, view, position, id) -> {

                    DatabaseHelper.UserSearchResult user =
                            users.get(position);

                    Intent intent = new Intent(
                            SearchUsersActivity.this,
                            PublicProfileActivity.class
                    );

                    intent.putExtra(
                            "profile_user_id",
                            user.id
                    );

                    startActivity(intent);
                }
        );

        // Search immediately when text changes
        editSearch.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        searchUsers(s.toString());
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );
    }

    private void searchUsers(String query) {

        users.clear();

        if (query.trim().isEmpty()) {

            textEmpty.setText(
                    "Enter a username to search."
            );

            textEmpty.setVisibility(View.VISIBLE);

            adapter.notifyDataSetChanged();
            return;
        }

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            users.addAll(
                    database.searchUsers(
                            query,
                            loggedInUserId
                    )
            );
        }

        adapter.notifyDataSetChanged();

        if (users.isEmpty()) {

            textEmpty.setText("No users found.");
            textEmpty.setVisibility(View.VISIBLE);

        } else {

            textEmpty.setVisibility(View.GONE);
        }
    }
}
