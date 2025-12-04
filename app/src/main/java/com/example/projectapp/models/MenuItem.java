package com.example.projectapp.models;

import com.google.firebase.firestore.Exclude;

public class MenuItem {
    @Exclude
    private String id; // Firestore doc id (excluded so not saved inside doc)
    private String name;
    private double price;
    private String category;
    private String imageUrl;
    private boolean available;
    private long createdAt;

    public MenuItem() {}

    // getters / setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
