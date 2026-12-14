
package com.example.founditapp;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    // Latest FOUND items
    private final List<Item> recentFoundItems =
            new ArrayList<>();

    private ItemAdapter recentAdapter;
    private TextView textNoRecentItems;

    // Profile button in the top-right corner
    private ImageButton profileShortcut;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_home,
                container,
                false
        );

        // Existing report buttons
        Button btnReportLost =
                view.findViewById(R.id.btnReportLost);

        Button btnReportFound =
                view.findViewById(R.id.btnReportFound);

        // Open LOST reporting form
        btnReportLost.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    ReportItemActivity.class
            );

            intent.putExtra("report_type", "LOST");
            startActivity(intent);
        });

        // Open FOUND reporting form
        btnReportFound.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    ReportItemActivity.class
            );

            intent.putExtra("report_type", "FOUND");
            startActivity(intent);
        });

        // Recently Found RecyclerView
        RecyclerView recyclerRecentItems =
                view.findViewById(R.id.recyclerRecentItems);

        textNoRecentItems =
                view.findViewById(R.id.textNoRecentItems);

        recyclerRecentItems.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        recyclerRecentItems.setNestedScrollingEnabled(false);

        recentAdapter = new ItemAdapter(
                recentFoundItems,
                item -> openItemDetails(item)
        );

        recyclerRecentItems.setAdapter(recentAdapter);


        View btnFindUsers =
                view.findViewById(R.id.btnFindUsers);

        btnFindUsers.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    SearchUsersActivity.class
            );

            startActivity(intent);
        });



// Open FoundIt Smart Search Assistant
        View btnAskFoundIt =
                view.findViewById(R.id.btnAskFoundIt);

        btnAskFoundIt.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    SearchAssistantActivity.class
            );

            startActivity(intent);
        });

        return view;
    }

    // Open details of a selected item
    private void openItemDetails(Item item) {

        Intent intent = new Intent(
                requireContext(),
                DetailsActivity.class
        );

        intent.putExtra(
                "item_id",
                item.getId()
        );

        intent.putExtra(
                "item_name",
                item.getName()
        );

        intent.putExtra(
                "item_status",
                item.getStatus()
        );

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

    // Refresh Home whenever it becomes visible
    @Override
    public void onResume() {
        super.onResume();

        if (recentAdapter != null) {

            try (DatabaseHelper database =
                         new DatabaseHelper(requireContext())) {

                List<Item> foundItems =
                        database.getItemsByStatus("FOUND");

                recentFoundItems.clear();

                // Display latest five FOUND items
                int count = Math.min(
                        5,
                        foundItems.size()
                );

                recentFoundItems.addAll(
                        foundItems.subList(0, count)
                );

                recentAdapter.notifyDataSetChanged();

                if (textNoRecentItems != null) {

                    if (recentFoundItems.isEmpty()) {

                        textNoRecentItems.setVisibility(
                                View.VISIBLE
                        );

                    } else {

                        textNoRecentItems.setVisibility(
                                View.GONE
                        );
                    }
                }
            }
        }


        // Show the profile button on Home
        showProfileShortcut();

        // Load the logged-in user's profile photo
        refreshProfileShortcutImage();

    }

    // Create a small circular profile button
    private void showProfileShortcut() {

        if (!isAdded() || profileShortcut != null) {
            return;
        }

        FrameLayout rootContainer =
                requireActivity().findViewById(
                        android.R.id.content
                );

        profileShortcut =
                new ImageButton(requireContext());

        // Profile icon
        profileShortcut.setImageResource(
                android.R.drawable.ic_menu_myplaces
        );

        profileShortcut.setColorFilter(
                Color.parseColor("#5C4033")
        );

        profileShortcut.setScaleType(
                ImageView.ScaleType.CENTER_INSIDE
        );

        profileShortcut.setPadding(
                dp(11),
                dp(11),
                dp(11),
                dp(11)
        );

        profileShortcut.setContentDescription(
                "Open My Profile"
        );

        // Circular background
        GradientDrawable circle =
                new GradientDrawable();

        circle.setShape(
                GradientDrawable.OVAL
        );

        circle.setColor(
                Color.parseColor("#FFF9F2")
        );

        circle.setStroke(
                dp(1),
                Color.parseColor("#D4C1B4")
        );

        profileShortcut.setBackground(circle);

        profileShortcut.setElevation(dp(4));

        // Position: top-right corner
        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        dp(48),
                        dp(48),
                        Gravity.TOP | Gravity.END
                );

        params.topMargin = dp(12);
        params.rightMargin = dp(16);

        rootContainer.addView(
                profileShortcut,
                params
        );

        // Open My Profile when clicked
        profileShortcut.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    ProfileActivity.class
            );

            startActivity(intent);
        });
    }


    // Update Home profile button with the logged-in user's photo
    private void refreshProfileShortcutImage() {

        if (!isAdded() || profileShortcut == null) {
            return;
        }

        // Default profile icon
        profileShortcut.setImageResource(
                android.R.drawable.ic_menu_myplaces
        );

        profileShortcut.setColorFilter(
                Color.parseColor("#5C4033")
        );

        profileShortcut.setScaleType(
                ImageView.ScaleType.CENTER_INSIDE
        );

        profileShortcut.setPadding(
                dp(11),
                dp(11),
                dp(11),
                dp(11)
        );

        // Keep the image circular
        profileShortcut.setClipToOutline(true);


        // Get the logged-in user's ID
        long currentUserId = requireContext()
                .getSharedPreferences(
                        "FoundItSession",
                        android.content.Context.MODE_PRIVATE
                )
                .getLong("logged_in_user_id", -1);

        if (currentUserId <= 0) {
            return;
        }


        // Read the profile from SQLite
        DatabaseHelper.UserProfile user;

        try (DatabaseHelper database =
                     new DatabaseHelper(requireContext())) {

            user = database.getUserProfile(currentUserId);
        }


        // Keep default icon if no photo exists
        if (user == null
                || user.avatarUri == null
                || user.avatarUri.trim().isEmpty()) {

            return;
        }


        // Display the saved profile photo
        try {

            profileShortcut.setImageURI(
                    Uri.parse(user.avatarUri)
            );

            if (profileShortcut.getDrawable() == null) {

                profileShortcut.setImageResource(
                        android.R.drawable.ic_menu_myplaces
                );

                return;
            }

            // Remove icon coloring from the real photo
            profileShortcut.clearColorFilter();

            // Fill the circular button with the photo
            profileShortcut.setScaleType(
                    ImageView.ScaleType.CENTER_CROP
            );

            profileShortcut.setPadding(0, 0, 0, 0);

        } catch (Exception e) {

            // Use default icon if the photo cannot be loaded
            profileShortcut.setImageResource(
                    android.R.drawable.ic_menu_myplaces
            );
        }
    }

    // Remove button when leaving Home
    private void removeProfileShortcut() {

        if (profileShortcut == null) {
            return;
        }

        if (profileShortcut.getParent()
                instanceof ViewGroup) {

            ViewGroup parent =
                    (ViewGroup) profileShortcut.getParent();

            parent.removeView(profileShortcut);
        }

        profileShortcut = null;
    }

    // Convert dp to pixels
    private int dp(int value) {

        return Math.round(
                value *
                        getResources()
                                .getDisplayMetrics()
                                .density
        );
    }

    @Override
    public void onPause() {

        removeProfileShortcut();

        super.onPause();
    }

    @Override
    public void onDestroyView() {

        removeProfileShortcut();
        recentAdapter = null;
        textNoRecentItems = null;

        super.onDestroyView();
    }
}
