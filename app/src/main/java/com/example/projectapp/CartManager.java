package com.example.projectapp;

import com.example.projectapp.models.CartItem;
import com.example.projectapp.models.MenuItem;

import java.util.ArrayList;
import java.util.List;

public class CartManager {
    private static CartManager instance;
    private final List<CartItem> items;

    private CartManager() { items = new ArrayList<>(); }

    public static synchronized CartManager getInstance() {
        if (instance == null) instance = new CartManager();
        return instance;
    }

    public List<CartItem> getItems() { return items; }

    public void addToCart(MenuItem menuItem) {
        for (CartItem ci : items) {
            if (ci.getMenuItem().getName().equals(menuItem.getName())) {
                ci.setQuantity(ci.getQuantity() + 1);
                return;
            }
        }
        items.add(new CartItem(menuItem, 1));
    }

    public void removeFromCart(CartItem item) { items.remove(item); }

    public void clearCart() { items.clear(); }

    public int totalItems() {
        int s = 0;
        for (CartItem ci : items) s += ci.getQuantity();
        return s;
    }

    public double totalPrice() {
        double sum = 0.0;
        for (CartItem ci : items) sum += ci.getTotalPrice();
        return sum;
    }
}
