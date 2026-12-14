
package com.example.founditapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.util.Map;
import java.util.HashMap;


public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "foundit.db";
    private static final int DATABASE_VERSION = 7;
    private static final String TABLE_ITEMS = "items";
    private static final String TABLE_USERS = "users";
    private static final String TABLE_FAVORITES = "favorites";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }



    private void createFavoritesTable(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_FAVORITES + " (" +
                        "user_id INTEGER NOT NULL, " +
                        "item_id INTEGER NOT NULL, " +
                        "created_at INTEGER NOT NULL, " +
                        "PRIMARY KEY (user_id, item_id), " +
                        "FOREIGN KEY (user_id) REFERENCES users(_id) ON DELETE CASCADE, " +
                        "FOREIGN KEY (item_id) REFERENCES items(_id) ON DELETE CASCADE" +
                        ")"
        );
    }


    @Override
    public void onCreate(SQLiteDatabase db) {

        String sql = "CREATE TABLE " + TABLE_ITEMS + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "category TEXT NOT NULL, " +
                "description TEXT NOT NULL, " +
                "location TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "photo_uri TEXT, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "created_at INTEGER NOT NULL, " +
                "event_date INTEGER, " +
                "user_id INTEGER, " +
                "is_resolved INTEGER NOT NULL DEFAULT 0, " +
                "resolved_at INTEGER" +
                ")";

        db.execSQL(sql);

        createUsersTable(db);
        createFavoritesTable(db);
    }



    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }


    // CREATE USERS TABLE
    private void createUsersTable(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " (" +
                        "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "first_name TEXT NOT NULL, " +
                        "last_name TEXT NOT NULL, " +
                        "username TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        "email TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        "phone TEXT, " +
                        "avatar_uri TEXT, " +
                        "share_phone INTEGER NOT NULL DEFAULT 0, " +
                        "share_email INTEGER NOT NULL DEFAULT 0, " +
                        "password_salt TEXT NOT NULL, " +
                        "password_hash TEXT NOT NULL" +
                        ")"
        );
    }

    // UPGRADE EXISTING DATABASE


    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        if (oldVersion < 2) {
            db.execSQL(
                    "ALTER TABLE items ADD COLUMN user_id INTEGER"
            );
        }

        if (oldVersion < 3) {
            createUsersTable(db);
        }

        if (oldVersion < 4) {
            db.execSQL(
                    "ALTER TABLE items ADD COLUMN event_date INTEGER"
            );
        }

        if (oldVersion < 5) {

            db.execSQL(
                    "ALTER TABLE items ADD COLUMN " +
                            "is_resolved INTEGER NOT NULL DEFAULT 0"
            );

            db.execSQL(
                    "ALTER TABLE items ADD COLUMN resolved_at INTEGER"
            );
        }

        if (oldVersion < 6) {
            createFavoritesTable(db);
        }


        if (oldVersion < 7) {

            boolean columnExists = false;

            try (Cursor cursor =
                         db.rawQuery("PRAGMA table_info(users)", null)) {

                int nameIndex =
                        cursor.getColumnIndexOrThrow("name");

                while (cursor.moveToNext()) {

                    if ("share_email".equals(
                            cursor.getString(nameIndex))) {

                        columnExists = true;
                        break;
                    }
                }
            }

            if (!columnExists) {
                db.execSQL(
                        "ALTER TABLE users ADD COLUMN " +
                                "share_email INTEGER NOT NULL DEFAULT 0"
                );
            }
        }

    }


    // INSERT NEW LOST OR FOUND ITEM
    public long insertItem(
            String name,
            String category,
            String description,
            String location,
            String status,
            String photoUri,
            Double latitude,
            Double longitude) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", name);
        values.put("category", category);
        values.put("description", description);
        values.put("location", location);
        values.put("status", status);
        values.put("photo_uri", photoUri);
        values.put("created_at", System.currentTimeMillis());

        if (latitude != null && longitude != null) {
            values.put("latitude", latitude);
            values.put("longitude", longitude);
        }

        return db.insert(TABLE_ITEMS, null, values);
    }

    // GET LOST OR FOUND ITEMS
    public List<Item> getItemsByStatus(String status) {

        List<Item> items = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                null,
                "status = ?",
                new String[]{status},
                null,
                null,
                "created_at DESC, _id DESC")) {

            while (cursor.moveToNext()) {

                String id = cursor.getString(
                        cursor.getColumnIndexOrThrow("_id")
                );

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("name")
                );

                String description = cursor.getString(
                        cursor.getColumnIndexOrThrow("description")
                );

                String location = cursor.getString(
                        cursor.getColumnIndexOrThrow("location")
                );

                String itemStatus = cursor.getString(
                        cursor.getColumnIndexOrThrow("status")
                );

                String photoUri = cursor.getString(
                        cursor.getColumnIndexOrThrow("photo_uri")
                );

                Item item = new Item(
                        id,
                        name,
                        description,
                        location,
                        itemStatus,
                        android.R.drawable.ic_menu_gallery
                );

                item.setPhotoUri(photoUri);

                items.add(item);
            }
        }

        return items;
    }

    // GET ITEMS WITH MAP COORDINATES
    public Cursor getItemsWithCoordinates() {

        return getReadableDatabase().rawQuery(
                "SELECT _id, name, description, location, " +
                        "status, photo_uri, latitude, longitude " +
                        "FROM items " +
                        "WHERE latitude IS NOT NULL " +
                        "AND longitude IS NOT NULL " +
                        "AND is_resolved = 0 " +
                        "ORDER BY created_at DESC, _id DESC",
                null
        );
    }

    // UPDATE PHOTO OF EXISTING ITEM
    public int updateItemPhoto(String itemId, String photoUri) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("photo_uri", photoUri);

        return db.update(
                TABLE_ITEMS,
                values,
                "_id = ?",
                new String[]{itemId}
        );
    }

    // DELETE ITEM
    public int deleteItem(String id) {

        return getWritableDatabase().delete(
                TABLE_ITEMS,
                "_id = ?",
                new String[]{id}
        );
    }



    public long insertUser(
            String firstName,
            String lastName,
            String username,
            String email,
            String passwordSalt,
            String passwordHash) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("first_name", firstName);
        values.put("last_name", lastName);
        values.put("username", username);
        values.put("email", email);
        values.put("password_salt", passwordSalt);
        values.put("password_hash", passwordHash);

        return db.insert("users", null, values);
    }


    // RESULT OF PASSWORD HASHING
    public static class PasswordHashResult {

        public final String salt;
        public final String hash;

        public PasswordHashResult(String salt, String hash) {
            this.salt = salt;
            this.hash = hash;
        }
    }

    // HASH PASSWORD DURING REGISTRATION
    public static PasswordHashResult hashPassword(
            String password) throws Exception {

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        byte[] hash = derivePasswordHash(password, salt);

        return new PasswordHashResult(
                Base64.encodeToString(salt, Base64.NO_WRAP),
                Base64.encodeToString(hash, Base64.NO_WRAP)
        );
    }

    // VERIFY PASSWORD DURING LOGIN
    public static boolean verifyPassword(
            String password,
            String savedSalt,
            String savedHash) throws Exception {

        byte[] salt = Base64.decode(
                savedSalt, Base64.NO_WRAP
        );

        byte[] expectedHash = Base64.decode(
                savedHash, Base64.NO_WRAP
        );

        byte[] actualHash =
                derivePasswordHash(password, salt);

        return MessageDigest.isEqual(
                expectedHash,
                actualHash
        );
    }

    // INTERNAL METHOD FOR PASSWORD HASHING
    private static byte[] derivePasswordHash(
            String password,
            byte[] salt) throws Exception {

        char[] passwordChars = password.toCharArray();

        PBEKeySpec spec = new PBEKeySpec(
                passwordChars,
                salt,
                210000,
                256
        );

        try {

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            return factory.generateSecret(spec)
                    .getEncoded();

        } finally {

            spec.clearPassword();
            Arrays.fill(passwordChars, '\0');
        }
    }


    // CHECK LOGIN CREDENTIALS
    // Returns the user ID if login succeeds, -1 otherwise.
    public long authenticateUser(
            String usernameOrEmail,
            String password) throws Exception {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{
                        "_id",
                        "password_salt",
                        "password_hash"
                },
                "username = ? OR email = ?",
                new String[]{
                        usernameOrEmail,
                        usernameOrEmail
                },
                null,
                null,
                null,
                "1"
        )) {

            if (!cursor.moveToFirst()) {
                return -1;
            }

            long userId = cursor.getLong(
                    cursor.getColumnIndexOrThrow("_id")
            );

            String salt = cursor.getString(
                    cursor.getColumnIndexOrThrow("password_salt")
            );

            String hash = cursor.getString(
                    cursor.getColumnIndexOrThrow("password_hash")
            );

            boolean correctPassword =
                    verifyPassword(password, salt, hash);

            return correctPassword ? userId : -1;
        }
    }


    // DATA FOR MY PROFILE
    public static class UserProfile {

        public final String firstName;
        public final String lastName;
        public final String username;
        public final String email;
        public final String phone;
        public final String avatarUri;
        public final boolean sharePhone;

        public UserProfile(
                String firstName,
                String lastName,
                String username,
                String email,
                String phone,
                String avatarUri,
                boolean sharePhone) {

            this.firstName = firstName;
            this.lastName = lastName;
            this.username = username;
            this.email = email;
            this.phone = phone;
            this.avatarUri = avatarUri;
            this.sharePhone = sharePhone;
        }
    }

    // GET CURRENT USER'S PROFILE
    public UserProfile getUserProfile(long userId) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{
                        "first_name",
                        "last_name",
                        "username",
                        "email",
                        "phone",
                        "avatar_uri",
                        "share_phone"
                },
                "_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        )) {

            if (!cursor.moveToFirst()) {
                return null;
            }

            return new UserProfile(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5),
                    cursor.getInt(6) == 1
            );
        }
    }

    // SAVE CHANGES TO PROFILE
    public int updateUserProfile(
            long userId,
            String firstName,
            String lastName,
            String phone,
            String avatarUri,
            boolean sharePhone) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("first_name", firstName);
        values.put("last_name", lastName);
        values.put("phone", phone);
        values.put("avatar_uri", avatarUri);
        values.put("share_phone", sharePhone ? 1 : 0);

        return db.update(
                TABLE_USERS,
                values,
                "_id = ?",
                new String[]{String.valueOf(userId)}
        );
    }


    // INSERT ITEM AND LINK IT TO THE LOGGED-IN USER
    public long insertItem(//Секој предмет го зачувува id на тој кој го пријавил
            String name,
            String category,
            String description,
            String location,
            String status,
            String photoUri,
            Double latitude,
            Double longitude,
            long userId) {

        if (userId <= 0) {
            return -1;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", name);
        values.put("category", category);
        values.put("description", description);
        values.put("location", location);
        values.put("status", status);
        values.put("photo_uri", photoUri);
        values.put("created_at", System.currentTimeMillis());
        values.put("user_id", userId);

        if (latitude != null && longitude != null) {
            values.put("latitude", latitude);
            values.put("longitude", longitude);
        }

        return db.insert(TABLE_ITEMS, null, values);
    }


    // PUBLIC REPORTER INFORMATION FOR ITEM DETAILS
    public static class ItemReporter {

        public final String firstName;
        public final String lastName;
        public final String username;
        public final String publicPhone;

        public ItemReporter(
                String firstName,
                String lastName,
                String username,
                String publicPhone) {

            this.firstName = firstName;
            this.lastName = lastName;
            this.username = username;
            this.publicPhone = publicPhone;
        }
    }

    // FIND THE USER WHO REPORTED AN ITEM
    public ItemReporter getItemReporter(
            String itemId,
            String itemName,
            String itemStatus) {

        if (itemId == null ||
                itemName == null ||
                itemStatus == null) {
            return null;
        }

        // Ignore dummy IDs that are not database IDs
        try {
            Long.parseLong(itemId);
        } catch (NumberFormatException e) {
            return null;
        }

        SQLiteDatabase db = getReadableDatabase();

        String sql =
                "SELECT u.first_name, u.last_name, " +
                        "u.username, " +
                        "CASE " +
                        "WHEN u.share_phone = 1 " +
                        "AND TRIM(COALESCE(u.phone, '')) <> '' " +
                        "THEN TRIM(u.phone) " +
                        "ELSE NULL END AS public_phone " +
                        "FROM " + TABLE_ITEMS + " i " +
                        "INNER JOIN " + TABLE_USERS + " u " +
                        "ON i.user_id = u._id " +
                        "WHERE i._id = ? " +
                        "AND i.name = ? " +
                        "AND i.status = ? " +
                        "LIMIT 1";

        try (Cursor cursor = db.rawQuery(
                sql,
                new String[]{
                        itemId,
                        itemName,
                        itemStatus
                }
        )) {

            if (!cursor.moveToFirst()) {
                return null;
            }

            return new ItemReporter(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
            );
        }
    }


    public double[] getItemCoordinates(String itemId) {

        if (itemId == null) {
            return null;
        }

        // Sample items such as "lost_001" have no database ID
        try {
            Long.parseLong(itemId);
        } catch (NumberFormatException e) {
            return null;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{"latitude", "longitude"},
                "_id = ?",
                new String[]{itemId},
                null,
                null,
                null
        )) {

            if (!cursor.moveToFirst()
                    || cursor.isNull(0)
                    || cursor.isNull(1)) {
                return null;
            }

            double latitude = cursor.getDouble(0);
            double longitude = cursor.getDouble(1);

            if (latitude < -90 || latitude > 90 ||
                    longitude < -180 || longitude > 180) {
                return null;
            }

            return new double[]{latitude, longitude};
        }
    }


    public Map<String, String> getItemCategoriesByStatus(
            String status) {

        Map<String, String> categories = new HashMap<>();

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{"_id", "category"},
                "status = ?",
                new String[]{status},
                null,
                null,
                null
        )) {

            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                String category = cursor.getString(1);

                categories.put(id, category);
            }
        }

        return categories;
    }


    public List<Item> getItemsByUserId(long userId) {

        List<Item> myItems = new ArrayList<>();
        Set<String> myItemIds = new HashSet<>();

        if (userId <= 0) {
            return myItems;
        }

        // Find IDs of items belonging to this user
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ITEMS,
                new String[]{"_id"},
                "user_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        )) {

            while (cursor.moveToNext()) {
                myItemIds.add(cursor.getString(0));
            }
        }

        // Get LOST posts belonging to the user
        for (Item item : getItemsByStatus("LOST")) {

            if (myItemIds.contains(item.getId())) {
                myItems.add(item);
            }
        }

        // Get FOUND posts belonging to the user
        for (Item item : getItemsByStatus("FOUND")) {

            if (myItemIds.contains(item.getId())) {
                myItems.add(item);
            }
        }

        // Newest posts first
        myItems.sort((a, b) ->
                Long.compare(
                        Long.parseLong(b.getId()),
                        Long.parseLong(a.getId())
                )
        );

        return myItems;
    }


    public static class ItemEditData {
        public String name;
        public String category;
        public String description;
        public String location;
        public String status;
        public String photoUri;
        public Double latitude;
        public Double longitude;
    }

    //Podatoci za edit na predmet - postoecki report
    public ItemEditData getOwnedItemForEdit(
            long itemId, long userId) {

        if (itemId <= 0 || userId <= 0) {
            return null;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{
                        "name",
                        "category",
                        "description",
                        "location",
                        "status",
                        "photo_uri",
                        "latitude",
                        "longitude"
                },
                "_id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(itemId),
                        String.valueOf(userId)
                },
                null,
                null,
                null
        )) {

            if (!cursor.moveToFirst()) {
                return null;
            }

            ItemEditData item = new ItemEditData();

            item.name = cursor.getString(0);
            item.category = cursor.getString(1);
            item.description = cursor.getString(2);
            item.location = cursor.getString(3);
            item.status = cursor.getString(4);
            item.photoUri = cursor.getString(5);

            item.latitude = cursor.isNull(6)
                    ? null : cursor.getDouble(6);

            item.longitude = cursor.isNull(7)
                    ? null : cursor.getDouble(7);

            return item;
        }
    }


    //Metod za izmenuvanje na objava
    public int updateOwnedItem(
            long itemId,
            long userId,
            String name,
            String category,
            String description,
            String location,
            String status,
            String photoUri,
            Double latitude,
            Double longitude) {

        if (itemId <= 0 || userId <= 0) {
            return 0;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", name);
        values.put("category", category);
        values.put("description", description);
        values.put("location", location);
        values.put("status", status);
        values.put("photo_uri", photoUri);

        if (latitude != null) {
            values.put("latitude", latitude);
        } else {
            values.putNull("latitude");
        }

        if (longitude != null) {
            values.put("longitude", longitude);
        } else {
            values.putNull("longitude");
        }

        return db.update(
                TABLE_ITEMS,
                values,
                "_id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(itemId),
                        String.valueOf(userId)
                }
        );
    }


    //metod za brisenje na korisnicka objava
    public int deleteOwnedItem(long itemId, long userId) {

        if (itemId <= 0 || userId <= 0) {
            return 0;
        }

        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_ITEMS,
                "_id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(itemId),
                        String.valueOf(userId)
                }
        );
    }



    public long getItemOwnerId(String itemId) {

        if (itemId == null || itemId.isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{"user_id"},
                "_id = ? AND user_id IS NOT NULL",
                new String[]{itemId},
                null,
                null,
                null
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        }

        return -1;
    }


    public static class UserSearchResult {

        public long id;
        public String username;
        public String fullName;

        public UserSearchResult(
                long id,
                String username,
                String fullName) {

            this.id = id;
            this.username = username;
            this.fullName = fullName;
        }
    }

    // Search registered users by username
    public List<UserSearchResult> searchUsers(
            String searchText,
            long loggedInUserId) {

        List<UserSearchResult> users = new ArrayList<>();

        if (searchText == null ||
                searchText.trim().isEmpty()) {
            return users;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                "users",
                new String[]{
                        "_id",
                        "username",
                        "first_name",
                        "last_name"
                },
                "username LIKE ? AND _id != ?",
                new String[]{
                        "%" + searchText.trim() + "%",
                        String.valueOf(loggedInUserId)
                },
                null,
                null,
                "username COLLATE NOCASE ASC",
                "30"
        )) {

            while (cursor.moveToNext()) {

                long id = cursor.getLong(0);
                String username = cursor.getString(1);
                String firstName = cursor.getString(2);
                String lastName = cursor.getString(3);

                String fullName =
                        firstName + " " + lastName;

                users.add(new UserSearchResult(
                        id,
                        username,
                        fullName
                ));
            }
        }

        return users;
    }


    public long getItemPostedAt(String itemId) {

        if (itemId == null || itemId.isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{"created_at"},
                "_id = ?",
                new String[]{itemId},
                null,
                null,
                null
        )) {

            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getLong(0);
            }
        }

        return -1;
    }


//citanje na datum
    public long getItemEventDate(String itemId) {

        if (itemId == null || itemId.isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{"event_date"},
                "_id = ?",
                new String[]{itemId},
                null,
                null,
                null
        )) {

            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getLong(0);
            }
        }

        return -1;
    }


//zacuvuvanje na datum
    public int setOwnedItemEventDate(
            long itemId,
            long userId,
            long eventDate) {

        if (itemId <= 0 || userId <= 0 || eventDate <= 0) {
            return 0;
        }

        ContentValues values = new ContentValues();

        values.put("event_date", eventDate);

        return getWritableDatabase().update(
                TABLE_ITEMS,
                values,
                "_id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(itemId),
                        String.valueOf(userId)
                }
        );
    }


    // Check whether an item has been returned
    public boolean isItemReturned(String itemId) {

        if (itemId == null || itemId.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ITEMS,
                new String[]{"is_resolved"},
                "_id = ?",
                new String[]{itemId},
                null,
                null,
                null
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0) == 1;
            }
        }

        return false;
    }


    // Mark a post as returned or reopen it.
// Only the original author can change its state.
    public boolean setOwnedItemReturned(
            long itemId,
            long userId,
            boolean returned) {

        if (itemId <= 0 || userId <= 0) {
            return false;
        }

        ContentValues values = new ContentValues();

        values.put("is_resolved", returned ? 1 : 0);

        if (returned) {
            values.put(
                    "resolved_at",
                    System.currentTimeMillis()
            );
        } else {
            values.putNull("resolved_at");
        }

        int updatedRows = getWritableDatabase().update(
                TABLE_ITEMS,
                values,
                "_id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(itemId),
                        String.valueOf(userId)
                }
        );

        return updatedRows > 0;
    }


    // Return only active LOST or FOUND items
    public List<Item> getActiveItemsByStatus(String status) {

        List<Item> activeItems = new ArrayList<>();

        for (Item item : getItemsByStatus(status)) {

            if (!isItemReturned(item.getId())) {
                activeItems.add(item);
            }
        }

        return activeItems;
    }


    public boolean isItemFavorite(long userId, long itemId) {

        if (userId <= 0 || itemId <= 0) {
            return false;
        }

        try (Cursor cursor = getReadableDatabase().query(
                TABLE_FAVORITES,
                new String[]{"item_id"},
                "user_id = ? AND item_id = ?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(itemId)
                },
                null,
                null,
                null
        )) {
            return cursor.moveToFirst();
        }
    }

//ADDING OR REMOVING A FAVORITE ITEM
    public boolean setItemFavorite(
            long userId,
            long itemId,
            boolean favorite) {

        if (userId <= 0 || itemId <= 0) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        if (favorite) {

            if (isItemFavorite(userId, itemId)) {
                return true;
            }

            ContentValues values = new ContentValues();

            values.put("user_id", userId);
            values.put("item_id", itemId);
            values.put(
                    "created_at",
                    System.currentTimeMillis()
            );

            try {
                return db.insert(
                        TABLE_FAVORITES,
                        null,
                        values
                ) != -1;
            } catch (android.database.sqlite.SQLiteConstraintException e) {
                return false;
            }

        } else {

            db.delete(
                    TABLE_FAVORITES,
                    "user_id = ? AND item_id = ?",
                    new String[]{
                            String.valueOf(userId),
                            String.valueOf(itemId)
                    }
            );

            return true;
        }
    }


    public List<Item> getFavoriteItemsForUser(long userId) {

        List<Item> favorites = new ArrayList<>();

        if (userId <= 0) {
            return favorites;
        }

        String sql =
                "SELECT i._id, i.name, i.description, " +
                        "i.location, i.status, i.photo_uri " +
                        "FROM " + TABLE_ITEMS + " i " +
                        "INNER JOIN " + TABLE_FAVORITES + " f " +
                        "ON i._id = f.item_id " +
                        "WHERE f.user_id = ? " +
                        "ORDER BY f.created_at DESC";

        try (Cursor cursor =
                     getReadableDatabase().rawQuery(
                             sql,
                             new String[]{String.valueOf(userId)}
                     )) {

            while (cursor.moveToNext()) {

                Item item = new Item(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        android.R.drawable.ic_menu_gallery
                );

                item.setPhotoUri(cursor.getString(5));

                favorites.add(item);
            }
        }

        return favorites;
    }


    // Check if a user allows public email sharing
    public boolean isUserEmailPublic(long userId) {

        if (userId <= 0) {
            return false;
        }

        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                new String[]{"share_email"},
                "_id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        )) {

            return cursor.moveToFirst()
                    && cursor.getInt(0) == 1;
        }
    }


    // Update email sharing preference
    public int setUserEmailPublic(
            long userId,
            boolean shareEmail) {

        if (userId <= 0) {
            return 0;
        }

        ContentValues values = new ContentValues();

        values.put("share_email", shareEmail ? 1 : 0);

        return getWritableDatabase().update(
                TABLE_USERS,
                values,
                "_id = ?",
                new String[]{String.valueOf(userId)}
        );
    }



}
