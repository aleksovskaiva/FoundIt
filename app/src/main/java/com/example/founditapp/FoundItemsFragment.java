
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class FoundItemsFragment extends Fragment {

    // All FOUND items
    private final List<Item> allItems = new ArrayList<>();

    // Items matching the selected filters
    private final List<Item> filteredItems = new ArrayList<>();

    // Categories and dates for each item
    private final Map<String, String> itemCategories =
            new HashMap<>();

    private final Map<String, Long> postedDates =
            new HashMap<>();

    private final Map<String, Long> eventDates =
            new HashMap<>();

    private ItemAdapter adapter;

    // Search and filter components
    private EditText editSearch;
    private EditText editLocationFilter;

    private Spinner spinnerCategory;
    private Spinner spinnerColor;
    private Spinner spinnerDateType;
    private Spinner spinnerDateRange;
    private Spinner spinnerDateSort;

    private TextView textNoResults;

    // Currently selected filters
    private String selectedCategory = "All categories";
    private String selectedColor = "All colors";
    private String selectedDateType = "Date Posted";
    private String selectedDateRange = "Any date";
    private String selectedDateSort = "Newest first";


    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_found_items,
                container,
                false
        );

        // Connect XML components
        RecyclerView recyclerView =
                view.findViewById(R.id.recyclerFoundItems);

        editSearch =
                view.findViewById(R.id.editSearchFound);

        editLocationFilter =
                view.findViewById(R.id.editFilterLocationFound);

        spinnerCategory =
                view.findViewById(R.id.spinnerCategoryFound);

        spinnerColor =
                view.findViewById(R.id.spinnerColorFound);

        spinnerDateType =
                view.findViewById(R.id.spinnerDateTypeFound);

        spinnerDateRange =
                view.findViewById(R.id.spinnerDateRangeFound);

        spinnerDateSort =
                view.findViewById(R.id.spinnerDateSortFound);

        textNoResults =
                view.findViewById(R.id.textNoFoundResults);


        // FILTER PANEL
        LinearLayout layoutFilters =
                view.findViewById(R.id.layoutFiltersFound);

        Button btnToggleFilters =
                view.findViewById(R.id.btnToggleFiltersFound);

        Button btnApplyFilters =
                view.findViewById(R.id.btnApplyFiltersFound);


        // Open or close filter panel
        btnToggleFilters.setOnClickListener(v -> {

            if (layoutFilters.getVisibility() == View.GONE) {

                layoutFilters.setVisibility(View.VISIBLE);
                btnToggleFilters.setText("HIDE FILTERS");

            } else {

                layoutFilters.setVisibility(View.GONE);
                btnToggleFilters.setText("SET FILTERS");
            }
        });


        // Close filter panel after selecting filters
        btnApplyFilters.setOnClickListener(v -> {

            layoutFilters.setVisibility(View.GONE);
            btnToggleFilters.setText("SET FILTERS");
        });


        // RECYCLERVIEW
        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        adapter = new ItemAdapter(
                filteredItems,
                item -> openDetails(item)
        );

        recyclerView.setAdapter(adapter);


        // SEARCH BAR
        editSearch.addTextChangedListener(new TextWatcher() {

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
        });


        // LOCATION FILTER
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


        // CATEGORY FILTER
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


        // COLOR FILTER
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


        // DATE TYPE FILTER
        setupDateSpinner(
                spinnerDateType,
                new String[]{
                        "Date Posted",
                        "Date Lost/Found"
                },
                0
        );


        // DATE RANGE FILTER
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


        // SORT BY DATE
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


    // Reload items when fragment becomes visible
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


    // LOAD FOUND ITEMS
    private void loadItems() {

        allItems.clear();
        itemCategories.clear();
        postedDates.clear();
        eventDates.clear();

        // Load real items from SQLite
        try (DatabaseHelper database =
                     new DatabaseHelper(requireContext())) {

            allItems.addAll(
                    database.getActiveItemsByStatus("FOUND")
            );

            itemCategories.putAll(
                    database.getItemCategoriesByStatus("FOUND")
            );

            // Read saved dates
            for (Item item : allItems) {

                long postedAt =
                        database.getItemPostedAt(item.getId());

                long eventDate =
                        database.getItemEventDate(item.getId());

                postedDates.put(item.getId(), postedAt);
                eventDates.put(item.getId(), eventDate);
            }
        }


        // EXAMPLE FOUND ITEMS

        addExample(new Item(
                "found_001",
                "Burgundy Handbag",
                "Handbag filled with things - looks like it is women's",
                "Centar, Skopje",
                "FOUND",
                R.drawable.bag_found
        ), "Bags & Backpacks");


        addExample(new Item(
                "found_002",
                "Silver Watch with brown wristband",
                "Silver wristwatch found near a bus stop.",
                "Skopjanka busstop in Aerodrom",
                "FOUND",
                R.drawable.watch_found
        ), "Jewelry & Accessories");


        addExample(new Item(
                "found_003",
                "Lion kids toy",
                "Plushie toy found in city park",
                "Gradski Park, kaj fontana",
                "FOUND",
                R.drawable.plushie_found
        ), "Toys");


        addExample(new Item(
                "found_004",
                "Grey Usb stick",
                "16 gb usb stick, a little damaged",
                "Kisela Voda, Skopje",
                "FOUND",
                R.drawable.usb_found
        ), "Electronics");


        addExample(new Item(
                "found_005",
                "Baby supplies bag",
                "Grey bag filled with baby supplies",
                "Restaraunt Aviator, Skopje",
                "FOUND",
                R.drawable.baby_found
        ), "Bags & Backpacks");


        addExample(new Item(
                "found_006",
                "Shpping bag with items",
                "Sephora shopping bag filled with 3 unopened items inside",
                "Centar, near Breadway coffee shop",
                "FOUND",
                R.drawable.shopping_found
        ), "Bags & Backpacks");
    }


    // Add example item
    private void addExample(Item item, String category) {

        allItems.add(item);

        itemCategories.put(
                item.getId(),
                category
        );
    }


    // CATEGORY SPINNER
    private void setupCategorySpinner() {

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

        // Include categories from SQLite
        for (String category : itemCategories.values()) {

            if (category != null
                    && !category.trim().isEmpty()) {

                categories.add(category.trim());
            }
        }

        List<String> options =
                new ArrayList<>(categories);

        ArrayAdapter<String> categoryAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        options
                );

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(categoryAdapter);

        int selectedIndex =
                options.indexOf(selectedCategory);

        if (selectedIndex < 0) {
            selectedIndex = 0;
        }

        spinnerCategory.setSelection(selectedIndex);
    }


    // SETUP DATE FILTER SPINNERS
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
                            View selectedView,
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


    // COLOR FILTER
    private boolean matchesColor(Item item) {

        if (selectedColor.equals("All colors")) {
            return true;
        }

        String text = (
                item.getName() + " " +
                        item.getDescription()
        ).toLowerCase(Locale.ROOT);

        String color =
                selectedColor.toLowerCase(Locale.ROOT);

        boolean matches = Pattern.compile(
                "\\b" + Pattern.quote(color) + "\\b"
        ).matcher(text).find();

        // Accept both Grey and Gray
        if (color.equals("grey") && !matches) {

            matches = Pattern.compile(
                    "\\bgray\\b"
            ).matcher(text).find();
        }

        return matches;
    }


    // SELECT DATE POSTED OR DATE LOST/FOUND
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


    // DATE RANGE FILTER
    private boolean matchesDate(Item item) {

        if (selectedDateRange.equals("Any date")) {
            return true;
        }

        long itemDate = getSelectedItemDate(item);

        if (itemDate <= 0) {
            return false;
        }

        // Start of current day
        Calendar start = Calendar.getInstance();

        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        // Start of next day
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


    // SORT ITEMS BY DATE
    private void sortItemsByDate() {

        filteredItems.sort((first, second) -> {

            long firstDate =
                    getSelectedItemDate(first);

            long secondDate =
                    getSelectedItemDate(second);

            // Items without dates appear last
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


    // APPLY SEARCH AND ALL FILTERS
    private void filterItems() {

        if (adapter == null
                || editSearch == null
                || editLocationFilter == null) {
            return;
        }

        // Main search query
        String searchText =
                editSearch.getText()
                        .toString()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        // Location filter query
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

            // CATEGORY
            boolean categoryMatches =
                    chosenCategory.equals("all categories")
                            || savedCategory.equals(chosenCategory)
                            || (chosenCategory.equals("wallets")
                            && savedCategory.equals("wallet"));


            // MAIN SEARCH
            String searchableText = (
                    item.getName() + " " +
                            item.getDescription() + " " +
                            item.getLocation() + " " +
                            category
            ).toLowerCase(Locale.ROOT);

            boolean textMatches =
                    searchableText.contains(searchText);


            // LOCATION FILTER
            boolean locationMatches =
                    locationQuery.isEmpty()
                            || (item.getLocation() != null
                            && item.getLocation()
                            .toLowerCase(Locale.ROOT)
                            .contains(locationQuery));


            // Add item only if every filter matches
            if (categoryMatches
                    && textMatches
                    && locationMatches
                    && matchesColor(item)
                    && matchesDate(item)) {

                filteredItems.add(item);
            }
        }

        // Sort before updating RecyclerView
        sortItemsByDate();

        adapter.notifyDataSetChanged();

        textNoResults.setVisibility(
                filteredItems.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }


    // OPEN ITEM DETAILS
    private void openDetails(Item item) {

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


    @Override
    public void onDestroyView() {

        adapter = null;
        editSearch = null;
        editLocationFilter = null;

        spinnerCategory = null;
        spinnerColor = null;
        spinnerDateType = null;
        spinnerDateRange = null;
        spinnerDateSort = null;

        textNoResults = null;

        super.onDestroyView();
    }
}
