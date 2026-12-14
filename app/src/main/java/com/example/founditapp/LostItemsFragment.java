
package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Button;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Calendar;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LostItemsFragment extends Fragment {

    // All LOST items, including examples and SQLite records
    private final List<Item> allItems = new ArrayList<>();

    // Only items matching the search
    private final List<Item> filteredItems = new ArrayList<>();

    // Category belonging to each item ID
    private final Map<String, String> itemCategories =
            new HashMap<>();

    private ItemAdapter adapter;
    private EditText editSearch;
    private Spinner spinnerCategory;
    private TextView textNoResults;
    private EditText editLocationFilter;

    private String selectedCategory = "All categories";
    private Spinner spinnerColor;
    private String selectedColor = "All colors";

    // Date filters
    private Spinner spinnerDateType;
    private Spinner spinnerDateRange;
    private Spinner spinnerDateSort;

    private String selectedDateType = "Date Posted";
    private String selectedDateRange = "Any date";
    private String selectedDateSort = "Newest first";

    // Saved dates for each item
    private final Map<String, Long> postedDates =
            new HashMap<>();

    private final Map<String, Long> eventDates =
            new HashMap<>();


    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_lost_items,
                container,
                false
        );

        RecyclerView recyclerView =
                view.findViewById(R.id.recyclerLostItems);

        editSearch =
                view.findViewById(R.id.editSearchLost);

        spinnerCategory =
                view.findViewById(R.id.spinnerCategoryLost);

        spinnerColor =
                view.findViewById(R.id.spinnerColorLost);


        spinnerDateType =
                view.findViewById(R.id.spinnerDateTypeLost);

        spinnerDateRange =
                view.findViewById(R.id.spinnerDateRangeLost);

        spinnerDateSort =
                view.findViewById(R.id.spinnerDateSortLost);

        editLocationFilter =
                view.findViewById(R.id.editFilterLocationLost);

        textNoResults =
                view.findViewById(R.id.textNoLostResults);


// Filter panel
        LinearLayout layoutFilters =
                view.findViewById(R.id.layoutFiltersLost);

        Button btnToggleFilters =
                view.findViewById(R.id.btnToggleFiltersLost);

        Button btnApplyFilters =
                view.findViewById(R.id.btnApplyFiltersLost);

// Show or hide the filters
        btnToggleFilters.setOnClickListener(v -> {

            if (layoutFilters.getVisibility() == View.GONE) {

                layoutFilters.setVisibility(View.VISIBLE);
                btnToggleFilters.setText("HIDE FILTERS");

            } else {

                layoutFilters.setVisibility(View.GONE);
                btnToggleFilters.setText("SET FILTERS");
            }
        });

// Close filters when DONE is pressed
        btnApplyFilters.setOnClickListener(v -> {

            layoutFilters.setVisibility(View.GONE);
            btnToggleFilters.setText("SET FILTERS");
        });


        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // The adapter displays only filtered items
        adapter = new ItemAdapter(
                filteredItems,
                item -> openDetails(item)
        );

        recyclerView.setAdapter(adapter);

        // Search as the user types
        editSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count) {

                filterItems();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });


// Filter when location text changes
        editLocationFilter.addTextChangedListener(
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

                        filterItems();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );


        // React when a category is selected
        spinnerCategory.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View selectedView,
                            int position,
                            long id) {

                        selectedCategory =
                                parent.getItemAtPosition(position)
                                        .toString();

                        filterItems();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );


// Available colors
        String[] colors = {
                "All colors",
                "Black",
                "White",
                "Grey",
                "Brown",
                "Red",
                "Blue",
                "Green",
                "Yellow",
                "Pink",
                "Purple",
                "Orange",
                "Silver",
                "Gold",
                "Burgundy",
                "Beige"
        };

        ArrayAdapter<String> colorAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        colors
                );

        colorAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerColor.setAdapter(colorAdapter);

// Filter whenever the user selects a color
        spinnerColor.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View selectedView,
                            int position,
                            long id) {

                        selectedColor = colors[position];

                        filterItems();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );



// Choose which date to use
        setupDateSpinner(
                spinnerDateType,
                new String[]{
                        "Date Posted",
                        "Date Lost/Found"
                },
                0
        );

// Choose date range
        setupDateSpinner(
                spinnerDateRange,
                new String[]{
                        "Any date",
                        "Today",
                        "Last 7 days",
                        "Last 30 days"
                },
                1
        );

// Choose sorting order
        setupDateSpinner(
                spinnerDateSort,
                new String[]{
                        "Newest first",
                        "Oldest first"
                },
                2
        );

        return view;
    }

    // Reload items when returning to LOST
    @Override
    public void onResume() {
        super.onResume();

        if (adapter == null) {
            return;
        }

        loadItems();
        setupCategorySpinner();
        filterItems();
    }

    private void loadItems() {

        allItems.clear();
        itemCategories.clear();

        postedDates.clear();
        eventDates.clear();



        try (DatabaseHelper database =
                     new DatabaseHelper(requireContext())) {

            allItems.addAll(
                    database.getActiveItemsByStatus("LOST")
            );

            itemCategories.putAll(
                    database.getItemCategoriesByStatus("LOST")
            );

            // Read dates of real SQLite posts
            for (Item item : allItems) {

                long postedAt =
                        database.getItemPostedAt(item.getId());

                long eventDate =
                        database.getItemEventDate(item.getId());

                postedDates.put(item.getId(), postedAt);
                eventDates.put(item.getId(), eventDate);
            }
        }


        // Existing example items
        addExample(new Item(
                "lost_001",
                "Brown Wallet",
                "Black leather wallet lost near the square.",
                "Centar, Skopje",
                "LOST",
                R.drawable.wallet_lost
        ), "Wallets");

        addExample(new Item(
                "lost_002",
                "House Keys",
                "House keys with a brown house keychain",
                "Karpos, Skopje",
                "LOST",
                R.drawable.keys_lost
        ), "Keys");

        addExample(new Item(
                "lost_003",
                "Kids Backpack",
                "Blue backpack with dogs.",
                "Aerodrom, Skopje",
                "LOST",
                R.drawable.backpack_lost
        ), "Bags & Backpacks");

        addExample(new Item(
                "lost_004",
                "Women's Ring",
                "White gold ring with a diamond.",
                "Feit Faculty, Karposh",
                "LOST",
                R.drawable.ring_lost
        ), "Jewelry & Accessories");

        addExample(new Item(
                "lost_005",
                "Book with hard cover",
                "Turquoise book - Pictures from Home Larry Sultan",
                "Kindergarten Detska Radost, Kapistec",
                "LOST",
                R.drawable.book_lost
        ), "Books");
    }

    private void addExample(Item item, String category) {
        allItems.add(item);
        itemCategories.put(item.getId(), category);
    }

    private void setupCategorySpinner() {

        // Fixed categories plus existing SQLite categories
        LinkedHashSet<String> categories =
                new LinkedHashSet<>();

        categories.add("All categories");
        categories.add("Electronics");
        categories.add("Wallets");
        categories.add("Keys");
        categories.add("Bags & Backpacks");
        categories.add("Documents");
        categories.add("Jewelry & Accessories");
        categories.add("Clothing");
        categories.add("Pets");
        categories.add("Books");
        categories.add("Toys");
        categories.add("Other");

        for (String category : itemCategories.values()) {

            if (category != null
                    && !category.trim().isEmpty()) {

                categories.add(category.trim());
            }
        }

        List<String> options =
                new ArrayList<>(categories);

        ArrayAdapter<String> spinnerAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        options
                );

        spinnerAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(spinnerAdapter);

        int selectedIndex =
                options.indexOf(selectedCategory);

        spinnerCategory.setSelection(
                selectedIndex >= 0 ? selectedIndex : 0
        );
    }

    private void filterItems() {

        if (adapter == null || editSearch == null) {
            return;
        }

        String searchText =
                editSearch.getText()
                        .toString()
                        .trim()
                        .toLowerCase(Locale.ROOT);


        String locationQuery =
                editLocationFilter.getText()
                        .toString()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        filteredItems.clear();

        for (Item item : allItems) {

            String category =
                    itemCategories.get(item.getId());

            if (category == null) {
                category = "";
            }


            String savedCategory =
                    category.trim().toLowerCase(Locale.ROOT);

            String chosenCategory =
                    selectedCategory.trim().toLowerCase(Locale.ROOT);

            boolean categoryMatches =
                    chosenCategory.equals("all categories")
                            || savedCategory.equals(chosenCategory)
                            || (chosenCategory.equals("wallets")
                            && savedCategory.equals("wallet"));

            // Search name, description, location, category
            String searchableText = (
                    item.getName() + " " +
                            item.getDescription() + " " +
                            item.getLocation() + " " +
                            category
            ).toLowerCase(Locale.ROOT);

            boolean textMatches =
                    searchableText.contains(searchText);



            boolean locationMatches =
                    locationQuery.isEmpty()
                            || (item.getLocation() != null
                            && item.getLocation()
                            .toLowerCase(Locale.ROOT)
                            .contains(locationQuery));


            if (categoryMatches
                    && textMatches
                    && matchesColor(item)
                    && matchesDate(item)
                    && locationMatches) {

                filteredItems.add(item);
            }


        }

        sortItemsByDate();
        adapter.notifyDataSetChanged();

        textNoResults.setVisibility(
                filteredItems.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    private void openDetails(Item item) {

        Intent intent = new Intent(
                requireContext(),
                DetailsActivity.class
        );

        // Keep item ID for reporter and map functionality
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

    @Override
    public void onDestroyView() {
        adapter = null;
        editSearch = null;
        spinnerCategory = null;
        editLocationFilter = null;
        textNoResults = null;
        super.onDestroyView();
    }


    private boolean matchesColor(Item item) {

        if (selectedColor.equals("All colors")) {
            return true;
        }

        // Search for color in name and description
        String text = (
                item.getName() + " " +
                        item.getDescription()
        ).toLowerCase(Locale.ROOT);

        String color =
                selectedColor.toLowerCase(Locale.ROOT);

        // Match a complete color word
        boolean matches = java.util.regex.Pattern.compile(
                "\\b" + java.util.regex.Pattern.quote(color) + "\\b"
        ).matcher(text).find();

        // Accept both Grey and Gray
        if (color.equals("grey") && !matches) {
            matches = java.util.regex.Pattern.compile(
                    "\\bgray\\b"
            ).matcher(text).find();
        }

        return matches;
    }



    private void setupDateSpinner(
            Spinner spinner,
            String[] options,
            int type) {

        ArrayAdapter<String> dateAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        options
                );

        dateAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(dateAdapter);

        spinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        String choice = options[position];

                        if (type == 0) {
                            selectedDateType = choice;
                        } else if (type == 1) {
                            selectedDateRange = choice;
                        } else {
                            selectedDateSort = choice;
                        }

                        filterItems();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );
    }


    private long getSelectedItemDate(Item item) {

        if (selectedDateType.equals("Date Lost/Found")) {

            return eventDates.getOrDefault(
                    item.getId(),
                    -1L
            );
        }

        return postedDates.getOrDefault(
                item.getId(),
                -1L
        );
    }

    private boolean matchesDate(Item item) {

        // No date filtering
        if (selectedDateRange.equals("Any date")) {
            return true;
        }

        long itemDate = getSelectedItemDate(item);

        // Posts without dates do not match
        if (itemDate <= 0) {
            return false;
        }

        // Start of today
        Calendar start = Calendar.getInstance();

        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        // Start of tomorrow
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_YEAR, 1);

        if (selectedDateRange.equals("Last 7 days")) {

            start.add(Calendar.DAY_OF_YEAR, -6);

        } else if (selectedDateRange.equals("Last 30 days")) {

            start.add(Calendar.DAY_OF_YEAR, -29);
        }

        return itemDate >= start.getTimeInMillis()
                && itemDate < end.getTimeInMillis();
    }


    private void sortItemsByDate() {

        filteredItems.sort((first, second) -> {

            long firstDate =
                    getSelectedItemDate(first);

            long secondDate =
                    getSelectedItemDate(second);

            // Items without dates go last
            if (firstDate <= 0 && secondDate <= 0) {
                return 0;
            }

            if (firstDate <= 0) {
                return 1;
            }

            if (secondDate <= 0) {
                return -1;
            }

            if (selectedDateSort.equals("Oldest first")) {

                return Long.compare(
                        firstDate,
                        secondDate
                );
            }

            return Long.compare(
                    secondDate,
                    firstDate
            );
        });
    }



}
