package com.example.founditapp;
public class Item {

    private String id;
    private String name;
    private String description;
    private String location;
    private String status;
    private int imageResId;
    private String photoUri;

    public Item(String id, String name,
                String description, String location,
                String status, int imageResId) {

        this.id = id;
        this.name = name;
        this.description = description;
        this.location = location;
        this.status = status;
        this.imageResId = imageResId;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getStatus() {
        return status;
    }

    public int getImageResId() {
        return imageResId;
    }

    public String getPhotoUri() {
        return photoUri;
    }

    public void setPhotoUri(String photoUri) {
        this.photoUri = photoUri;
    }
}

