package com.example.founditapp;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SmartSearchEngine {

    // Final search results
    public static class Result {

        public final String targetStatus;
        public final List<Item> matches;

        public Result(String targetStatus, List<Item> matches) {
            this.targetStatus = targetStatus;
            this.matches = matches;
        }
    }

    // Item with relevance score
    private static class RankedItem {

        Item item;
        int score;

        RankedItem(Item item, int score) {
            this.item = item;
            this.score = score;
        }
    }

    // Names of commonly lost objects
    private static final String[][] OBJECTS = {

            {"wallet", "wallets", "paricn", "parichn",
                    "novcan", "novchan"},

            {"key", "keys", "kluc", "kluch",
                    "kljuc", "kljuch"},

            {"backpack", "ranec", "ranci",
                    "ranc", "ranche"},

            {"bag", "bags", "handbag",
                    "torb", "canta", "chanta"},

            {"phone", "telefon", "mobile", "mobil"},

            {"watch", "casovn", "chasovn"},

            {"ring", "prsten"},

            {"laptop", "notebook", "kompjuter"},

            {"book", "kniga", "knigi", "knig"},

            {"headphones", "earphones", "earbuds",
                    "slusalk", "slushalk"},

            {"glasses", "naoc", "naoch", "ocila"},

            {"document", "dokument", "passport",
                    "pasos", "pasosh"},

            {"card", "karticka", "kartichka", "kartic"},

            {"jacket", "jakna", "jakni"},

            {"umbrella", "cador", "chador"}
    };

    // Common colors
    private static final String[][] COLORS = {

            {"black", "crn", "crna", "crno"},

            {"white", "bel", "bela", "belo"},

            {"red", "crven", "crvena", "crveno"},

            {"blue", "sin", "sina", "sino"},

            {"green", "zelen", "zelena", "zeleno"},

            {"yellow", "zolt", "zolta", "zholta"},

            {"brown", "kafeav", "kafeava", "braon"},

            {"gray", "grey", "siv", "siva", "sivo"},

            {"pink", "rozov", "rozova"},

            {"purple", "violetov", "violetova"},

            {"orange", "portokalov", "portokalova"},

            {"gold", "golden", "zlaten", "zlatna"},

            {"silver", "srebr", "silver"}
    };

    // Words which should not influence search
    private static final Set<String> STOP_WORDS =
            new HashSet<>(Arrays.asList(

                    "i", "a", "vo", "na", "so", "od",
                    "za", "do", "kaj", "okolu",

                    "jas", "mi", "go", "ja", "gi",
                    "eden", "edna", "edno",

                    "dali", "ima", "nekoj", "nekade",
                    "nekoi", "mozebi", "moze",

                    "baram", "baraj", "prebaraj",
                    "najdi", "najdete",

                    "izgubiv", "izguben", "izgubena",
                    "zagubiv", "najdov", "pronajdov",

                    "pred", "den", "dena", "denes",
                    "vcera", "vchera", "tri", "dva",

                    "the", "a", "an", "i", "my",
                    "me", "is", "are", "was",

                    "in", "on", "at", "near", "around",
                    "with", "for", "please",

                    "lost", "found", "missing",
                    "find", "search", "item"
            ));

    // Main search method
    public Result search(String query, List<Item> items) {

        List<Item> matches = new ArrayList<>();

        if (query == null || query.trim().isEmpty()
                || items == null) {

            return new Result("ALL", matches);
        }

        String cleanQuery = normalize(query);

        // Decide which type of posts to search
        String targetStatus = detectStatus(cleanQuery);

        // Recognize object names
        List<String[]> requestedObjects =
                findGroups(cleanQuery, OBJECTS);

        // Recognize colors
        List<String[]> requestedColors =
                findGroups(cleanQuery, COLORS);

        // Extract location specified by the user
        String requiredLocation = extractLocation(cleanQuery);


        // Extract other meaningful words
        Set<String> extraWords = new LinkedHashSet<>();

        for (String word : cleanQuery.split(" ")) {

            if (word.length() < 3) {
                continue;
            }

            if (STOP_WORDS.contains(word)) {
                continue;
            }

            if (isIntentWord(word)) {
                continue;
            }

            if (belongsToGroups(word, requestedObjects)
                    || belongsToGroups(word, requestedColors)) {
                continue;
            }

            extraWords.add(word);
        }

        List<RankedItem> ranked = new ArrayList<>();

        for (Item item : items) {

            if (item == null) {
                continue;
            }

            // Match the appropriate LOST/FOUND status
            if (!targetStatus.equals("ALL")
                    && !targetStatus.equalsIgnoreCase(
                    item.getStatus())) {

                continue;
            }

            String title = normalize(item.getName());
            String description =
                    normalize(item.getDescription());
            String location =
                    normalize(item.getLocation());

            int score = 0;
            boolean anyMatch = false;
            boolean objectMatched = false;

            // Object type is the most important criterion
            for (String[] group : requestedObjects) {

                int points = groupScore(
                        group, title, description, location
                );

                if (points > 0) {
                    score += points * 3;
                    anyMatch = true;
                    objectMatched = true;
                }
            }

            // Avoid completely different object types
            if (!requestedObjects.isEmpty()
                    && !objectMatched) {

                continue;
            }

            // Color matching
            for (String[] group : requestedColors) {

                int points = groupScore(
                        group, title, description, location
                );

                if (points > 0) {
                    score += points * 2;
                    anyMatch = true;
                }
            }


// STRICT COLOR FILTER
// If the user specifies a color, every result
// must contain that color in its name or description.
            boolean allColorsMatch = true;

            for (String[] group : requestedColors) {

                if (!containsAny(title + " " + description, group)) {
                    allColorsMatch = false;
                    break;
                }
            }

            if (!allColorsMatch) {
                continue;
            }


// STRICT LOCATION FILTER
// Every specified location word must match
// the item's saved location.
            if (!requiredLocation.isEmpty()) {

                boolean locationMatches = true;

                for (String locationWord :
                        requiredLocation.split(" ")) {

                    if (!containsTerm(location, locationWord)) {
                        locationMatches = false;
                        break;
                    }
                }

                if (!locationMatches) {
                    continue;
                }

                score += 15;
                anyMatch = true;
            }

            // Location, brand and other words
            for (String word : extraWords) {

                if (containsTerm(title, word)) {
                    score += 6;
                    anyMatch = true;

                } else if (containsTerm(location, word)) {
                    score += 7;
                    anyMatch = true;

                } else if (containsTerm(description, word)) {
                    score += 3;
                    anyMatch = true;
                }
            }

            // Never return completely unrelated posts
            if (!anyMatch) {
                continue;
            }

            ranked.add(new RankedItem(item, score));
        }

        // Highest relevance first
        ranked.sort(
                (first, second) ->
                        Integer.compare(
                                second.score,
                                first.score
                        )
        );

        // Return maximum 10 matching posts
        int limit = Math.min(10, ranked.size());

        for (int i = 0; i < limit; i++) {
            matches.add(ranked.get(i).item);
        }

        return new Result(targetStatus, matches);
    }


    // Extract location after words like "vo", "in", "near"
    private String extractLocation(String query) {

        String[] words = query.split(" ");

        for (int i = 0; i < words.length - 1; i++) {

            String word = words[i];

            boolean isLocationMarker =
                    word.equals("vo")
                            || word.equals("kaj")
                            || word.equals("blizu")
                            || word.equals("okolu")
                            || word.equals("in")
                            || word.equals("at")
                            || word.equals("near")
                            || word.equals("around");

            if (!isLocationMarker) {
                continue;
            }

            List<String> locationWords = new ArrayList<>();

            for (int j = i + 1;
                 j < words.length && locationWords.size() < 3;
                 j++) {

                String next = words[j];

                if (STOP_WORDS.contains(next)) {

                    if (!locationWords.isEmpty()) {
                        break;
                    }

                    continue;
                }

                if (isIntentWord(next)
                        || belongsToGroups(
                        next,
                        findGroups(query, OBJECTS))
                        || belongsToGroups(
                        next,
                        findGroups(query, COLORS))) {

                    break;
                }

                locationWords.add(next);
            }

            return String.join(" ", locationWords);
        }

        return "";
    }

    // Detect whether user lost or found something
    private String detectStatus(String query) {

        if (containsTerm(query, "izgub")
                || containsTerm(query, "zagub")
                || containsTerm(query, "lost")
                || containsTerm(query, "missing")) {

            // User lost an item: search FOUND posts
            return "FOUND";
        }

        if (containsTerm(query, "najdov")
                || containsTerm(query, "pronajdov")
                || containsTerm(query, "pronasov")
                || query.contains("i found")) {

            // User found an item: search LOST posts
            return "LOST";
        }

        // Otherwise search both types
        return "ALL";
    }

    private boolean isIntentWord(String word) {

        return word.startsWith("izgub")
                || word.startsWith("zagub")
                || word.startsWith("najdov")
                || word.startsWith("pronajd")
                || word.startsWith("pronas");
    }

    // Identify groups mentioned in the query
    private List<String[]> findGroups(
            String query,
            String[][] groups) {

        List<String[]> found = new ArrayList<>();

        for (String[] group : groups) {

            if (containsAny(query, group)) {
                found.add(group);
            }
        }

        return found;
    }

    private boolean belongsToGroups(
            String word,
            List<String[]> groups) {

        for (String[] group : groups) {

            for (String alias : group) {

                String normalizedAlias = normalize(alias);

                if (word.startsWith(normalizedAlias)) {
                    return true;
                }
            }
        }

        return false;
    }

    // Higher scores for words found in titles
    private int groupScore(
            String[] group,
            String title,
            String description,
            String location) {

        if (containsAny(title, group)) {
            return 8;
        }

        if (containsAny(description, group)) {
            return 5;
        }

        if (containsAny(location, group)) {
            return 2;
        }

        return 0;
    }

    private boolean containsAny(
            String text,
            String[] aliases) {

        for (String alias : aliases) {

            if (containsTerm(text, normalize(alias))) {
                return true;
            }
        }

        return false;
    }

    // Match complete words and word beginnings
    private boolean containsTerm(
            String text,
            String term) {

        if (text == null || term == null
                || term.isEmpty()) {
            return false;
        }

        String cleanTerm = normalize(term);

        for (String word : text.split(" ")) {

            if (word.startsWith(cleanTerm)) {
                return true;
            }
        }

        return false;
    }

    // Convert Macedonian Cyrillic to Latin
    private String transliterate(String text) {

        String[] from = {
                "а", "б", "в", "г", "д", "ѓ", "е",
                "ж", "з", "ѕ", "и", "ј", "к", "л",
                "љ", "м", "н", "њ", "о", "п", "р",
                "с", "т", "ќ", "у", "ф", "х", "ц",
                "ч", "џ", "ш"
        };

        String[] to = {
                "a", "b", "v", "g", "d", "gj", "e",
                "zh", "z", "dz", "i", "j", "k", "l",
                "lj", "m", "n", "nj", "o", "p", "r",
                "s", "t", "kj", "u", "f", "h", "c",
                "ch", "dz", "sh"
        };

        for (int i = 0; i < from.length; i++) {
            text = text.replace(from[i], to[i]);
        }

        return text;
    }

    // Standardize text for comparison
    private String normalize(String text) {

        if (text == null) {
            return "";
        }

        String result =
                text.toLowerCase(Locale.ROOT);

        result = transliterate(result);

        result = Normalizer.normalize(
                result,
                Normalizer.Form.NFD
        );

        result = result.replaceAll(
                "\\p{M}+", ""
        );

        // Make different Latin spellings comparable
        result = result
                .replace("ch", "c")
                .replace("sh", "s")
                .replace("zh", "z");

        result = result.replaceAll(
                "[^a-z0-9]+", " "
        );

        return result.trim()
                .replaceAll("\\s+", " ");
    }
}

