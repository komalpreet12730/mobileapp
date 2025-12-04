package com.example.projectapp.models;

public class CartItem {
    private MenuItem menuItem;
    private int quantity;

    public CartItem() {}

    public CartItem(MenuItem menuItem, int quantity) {
        this.menuItem = menuItem;
        this.quantity = quantity;
    }

    public MenuItem getMenuItem() { return menuItem; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int q) { this.quantity = q; }
    public double getTotalPrice() { return menuItem.getPrice() * quantity; }
}
