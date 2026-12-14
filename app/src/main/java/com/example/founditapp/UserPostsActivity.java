
package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.Button;
import android.widget.LinearLayout;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class UserPostsActivity extends AppCompatActivity {

    private TextView textNoMyPosts;
    private final List<Item> items = new ArrayList<>();
    private ItemAdapter adapter;

    private long currentUserId;
    private long displayedUserId;
    private boolean isOwnProfile;


    private boolean showReturnedPosts = false;

    private Button btnActivePosts;
    private Button btnReturnedPosts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_user_posts);

        // Logged-in user
        currentUserId = getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).getLong("logged_in_user_id", -1);

        if (currentUserId <= 0) {
            finish();
            return;
        }

        // Which user's posts should we display?
        displayedUserId = getIntent().getLongExtra(
                "posts_user_id",
                currentUserId
        );

        if (displayedUserId <= 0) {
            finish();
            return;
        }

        // Check if these posts belong to us
        isOwnProfile = currentUserId == displayedUserId;


// ACTIVE / RETURNED TABS
        LinearLayout layoutPostsTabs =
                findViewById(R.id.layoutPostsTabs);

        btnActivePosts =
                findViewById(R.id.btnActivePosts);

        btnReturnedPosts =
                findViewById(R.id.btnReturnedPosts);

        if (isOwnProfile) {

            layoutPostsTabs.setVisibility(View.VISIBLE);

            btnActivePosts.setOnClickListener(v -> {
                showReturnedPosts = false;
                updateTabAppearance();
                loadPosts();
            });

            btnReturnedPosts.setOnClickListener(v -> {
                showReturnedPosts = true;
                updateTabAppearance();
                loadPosts();
            });

            updateTabAppearance();

        } else {
            layoutPostsTabs.setVisibility(View.GONE);
        }

        TextView btnBack =
                findViewById(R.id.btnMyPostsBack);

        TextView textTitle =
                findViewById(R.id.textPostsTitle);

        TextView textSubtitle =
                findViewById(R.id.textPostsSubtitle);

        textNoMyPosts =
                findViewById(R.id.textNoMyPosts);

        btnBack.setOnClickListener(v -> finish());

        // Change screen title based on whose posts these are
        if (isOwnProfile) {

            textTitle.setText("My Posts");

            textSubtitle.setText(
                    "Manage your lost and found reports"
            );

            btnBack.setText("‹  Back to Profile");

        } else {

            DatabaseHelper.UserProfile user;

            try (DatabaseHelper database =
                         new DatabaseHelper(this)) {

                user = database.getUserProfile(displayedUserId);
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

            textTitle.setText("Posts by @" + user.username);

            textSubtitle.setText(
                    "Lost and found reports by this user"
            );

            btnBack.setText("‹  Back to User Profile");
        }

        // RecyclerView
        RecyclerView recyclerView =
                findViewById(R.id.recyclerMyPosts);

        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new ItemAdapter(
                items,
                item -> {

                    if (isOwnProfile) {
                        // Own posts: View, Edit, Delete
                        showPostOptions(item);
                    } else {
                        // Other user's posts: View only
                        openItemDetails(item);
                    }
                }
        );

        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            loadPosts();
        }
    }


    private void loadPosts() {

        items.clear();

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            // Get all reports belonging to the user
            List<Item> allUserPosts =
                    database.getItemsByUserId(displayedUserId);

            for (Item item : allUserPosts) {

                boolean returned =
                        database.isItemReturned(item.getId());

                if (isOwnProfile) {

                    // Show Active or Returned tab
                    if (returned == showReturnedPosts) {
                        items.add(item);
                    }

                } else {

                    // Other users can browse active posts only
                    if (!returned) {
                        items.add(item);
                    }
                }
            }
        }

        adapter.notifyDataSetChanged();

        textNoMyPosts.setVisibility(
                items.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );

        if (items.isEmpty()) {

            if (isOwnProfile) {

                textNoMyPosts.setText(
                        showReturnedPosts
                                ? "You have no returned items yet."
                                : "You have no active posts."
                );

            } else {

                textNoMyPosts.setText(
                        "This user has no active posts."
                );
            }
        }
    }


    // Show options only for our own posts
    private void showPostOptions(Item item) {

        String[] options = {
                "View Details",
                "Edit Post",
                "Delete Post"
        };

        new AlertDialog.Builder(this)
                .setTitle(item.getName())
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        openItemDetails(item);
                    }

                    if (which == 1) {
                        editPost(item);
                    }

                    if (which == 2) {
                        confirmDelete(item);
                    }
                })
                .show();
    }

    private void editPost(Item item) {

        if (!isOwnProfile) {
            return;
        }

        Intent intent = new Intent(
                this,
                ReportItemActivity.class
        );

        intent.putExtra(
                "edit_item_id",
                Long.parseLong(item.getId())
        );

        startActivity(intent);
    }

    private void confirmDelete(Item item) {

        if (!isOwnProfile) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete post?")
                .setMessage(
                        "Are you sure you want to delete \""
                                + item.getName()
                                + "\"? This cannot be undone."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE", (dialog, which) -> {

                    int deletedRows;

                    try (DatabaseHelper database =
                                 new DatabaseHelper(this)) {

                        deletedRows = database.deleteOwnedItem(
                                Long.parseLong(item.getId()),
                                currentUserId
                        );
                    }

                    if (deletedRows > 0) {

                        Toast.makeText(
                                this,
                                "Post deleted successfully!",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadPosts();

                    } else {

                        Toast.makeText(
                                this,
                                "Could not delete post.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .show();
    }

    private void openItemDetails(Item item) {

        Intent intent = new Intent(
                this,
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


    private void updateTabAppearance() {

        int brown = Color.parseColor("#5C4033");
        int beige = Color.parseColor("#E9DFD5");
        int white = Color.WHITE;

        btnActivePosts.setBackgroundTintList(
                ColorStateList.valueOf(
                        showReturnedPosts ? beige : brown
                )
        );

        btnActivePosts.setTextColor(
                showReturnedPosts ? brown : white
        );

        btnReturnedPosts.setBackgroundTintList(
                ColorStateList.valueOf(
                        showReturnedPosts ? brown : beige
                )
        );

        btnReturnedPosts.setTextColor(
                showReturnedPosts ? white : brown
        );
    }

}
