
package com.example.founditapp;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SearchAssistantActivity extends AppCompatActivity {

    private EditText editAssistantMessage;
    private LinearLayout chatMessagesContainer;
    private ScrollView assistantScrollView;
    private RecyclerView recyclerAssistantResults;

    private final List<Item> searchResults = new ArrayList<>();

    private ItemAdapter resultsAdapter;

    private SmartSearchEngine searchEngine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_search_assistant);

        // Initialize views
        editAssistantMessage =
                findViewById(R.id.editAssistantMessage);

        chatMessagesContainer =
                findViewById(R.id.chatMessagesContainer);

        assistantScrollView =
                findViewById(R.id.assistantScrollView);

        recyclerAssistantResults =
                findViewById(R.id.recyclerAssistantResults);

        Button btnAssistantSend =
                findViewById(R.id.btnAssistantSend);

        TextView btnAssistantBack =
                findViewById(R.id.btnAssistantBack);

        // Initialize smart search engine
        searchEngine = new SmartSearchEngine();

        // Setup results RecyclerView
        recyclerAssistantResults.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerAssistantResults.setNestedScrollingEnabled(false);

        resultsAdapter = new ItemAdapter(
                searchResults,
                item -> openItemDetails(item)
        );

        recyclerAssistantResults.setAdapter(resultsAdapter);

        // Back button
        btnAssistantBack.setOnClickListener(
                v -> finish()
        );

        // Send message button
        btnAssistantSend.setOnClickListener(
                v -> sendMessage()
        );
    }

    // Read the user's message
    private void sendMessage() {

        String message = editAssistantMessage
                .getText()
                .toString()
                .trim();

        if (message.isEmpty()) {

            editAssistantMessage.setError(
                    "Please describe your item."
            );

            return;
        }

        // Display user's message
        addChatMessage(message, true);

        // Clear input field
        editAssistantMessage.setText("");

        // Search the local database
        performSmartSearch(message);
    }

    // Search LOST and FOUND reports
    private void performSmartSearch(String message) {

        List<Item> allItems = new ArrayList<>();

        // Only active, non-returned items are included
        try (DatabaseHelper database =
                     new DatabaseHelper(this)) {

            allItems.addAll(
                    database.getActiveItemsByStatus("LOST")
            );

            allItems.addAll(
                    database.getActiveItemsByStatus("FOUND")
            );
        }

        // Analyze the message and rank matching items
        SmartSearchEngine.Result result =
                searchEngine.search(message, allItems);

        searchResults.clear();
        searchResults.addAll(result.matches);

        resultsAdapter.notifyDataSetChanged();

        // No results found
        if (searchResults.isEmpty()) {

            recyclerAssistantResults.setVisibility(
                    View.GONE
            );

            addChatMessage(
                    "I couldn't find any matching active reports. "
                            + "Try describing the item using "
                            + "its name, color or location.",
                    false
            );

            return;
        }

        // Generate assistant response
        String response;

        if (result.targetStatus.equals("FOUND")) {

            response =
                    "Since you lost an item, I searched "
                            + "the FOUND reports.\n\n";

        } else if (result.targetStatus.equals("LOST")) {

            response =
                    "Since you found an item, I searched "
                            + "the LOST reports.\n\n";

        } else {

            response =
                    "I searched both LOST and FOUND reports.\n\n";
        }

        response +=
                "I found " + searchResults.size()
                        + " potentially matching "
                        + (searchResults.size() == 1
                        ? "report."
                        : "reports.")
                        + "\n\nTap a result below "
                        + "to see its details.";

        // Show assistant response
        addChatMessage(response, false);

        // Show matching items
        recyclerAssistantResults.setVisibility(
                View.VISIBLE
        );

        scrollToBottom();
    }

    // Display a chat bubble
    private void addChatMessage(
            String message,
            boolean isUser) {

        TextView messageView =
                new TextView(this);

        messageView.setText(message);

        messageView.setTextSize(15);

        messageView.setTextColor(
                Color.parseColor(
                        isUser ? "#FFFFFF" : "#5C4033"
                )
        );

        messageView.setPadding(
                dp(16),
                dp(13),
                dp(16),
                dp(13)
        );

        // Rounded bubble background
        GradientDrawable bubble =
                new GradientDrawable();

        bubble.setColor(
                Color.parseColor(
                        isUser ? "#5C4033" : "#FFF9F2"
                )
        );

        bubble.setCornerRadius(dp(18));

        if (!isUser) {

            bubble.setStroke(
                    dp(1),
                    Color.parseColor("#E5D8CB")
            );
        }

        messageView.setBackground(bubble);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.gravity =
                isUser ? Gravity.END : Gravity.START;

        params.topMargin = dp(12);

        params.bottomMargin = dp(4);

        params.leftMargin = isUser ? dp(45) : 0;

        params.rightMargin = isUser ? 0 : dp(45);

        chatMessagesContainer.addView(
                messageView,
                params
        );

        scrollToBottom();
    }

    // Open selected item details
    private void openItemDetails(Item item) {

        Intent intent = new Intent(
                SearchAssistantActivity.this,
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

    // Scroll to the latest message
    private void scrollToBottom() {

        assistantScrollView.post(
                () -> assistantScrollView.fullScroll(
                        View.FOCUS_DOWN
                )
        );
    }

    // Convert dp to pixels
    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
