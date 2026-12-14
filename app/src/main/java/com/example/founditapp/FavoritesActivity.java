package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class FavoritesActivity extends AppCompatActivity {

    private final List<Item> favoriteItems =
            new ArrayList<>();

    private ItemAdapter adapter;
    private TextView textNoFavorites;

    private long currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_favorites);

        // Get logged-in user
        currentUserId = getSharedPreferences(
                "FoundItSession",
                MODE_PRIVATE
        ).getLong("logged_in_user_id", -1);

        if (currentUserId <= 0) {
            finish();
            return;
        }

        TextView btnBack =
                findViewById(R.id.btnFavoritesBack);

        textNoFavorites =
                findViewById(R.id.textNoFavorites);

        RecyclerView recyclerView =
                findViewById(R.id.recyclerFavorites);

        btnBack.setOnClickListener(v -> finish());

        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new ItemAdapter(
                favoriteItems,
                item -> openItemDetails(item)
        );

        recyclerView.setAdapter(adapter);
    }


    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            loadFavorites();
        }
    }


    // Load favorites of the logged-in user
    private void loadFavorites() {

        favoriteItems.clear();

        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            favoriteItems.addAll(
                    database.getFavoriteItemsForUser(
                            currentUserId
                    )
            );
        }

        adapter.notifyDataSetChanged();

        textNoFavorites.setVisibility(
                favoriteItems.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }


    // Open the selected item's details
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
}
