package com.example.projectapp;



public class CategoryItem {

    private final String title;
    private final String key;
    private final int drawableRes;

    public CategoryItem(String title, String key, int drawableRes) {
        this.title = title;
        this.key = key;
        this.drawableRes = drawableRes;
    }

    public String getTitle() { return title; }
    public String getKey() { return key; }
    public int getDrawableRes() { return drawableRes; }
}
