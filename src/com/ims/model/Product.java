package com.ims.model;

import java.io.Serializable;

import com.ims.util.InsufficientStockException;

public class Product extends Item implements Serializable {
    private static final long serialVersionUID = 1L;
    private double price;
    private int quantity;
    private String category;
    private Supplier supplier; // nullable

    public Product(String name, double price, int quantity, String category, Supplier supplier) {
        super(name);
        this.price = price;
        this.quantity = quantity;
        this.category = category;
        this.supplier = supplier;
    }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public synchronized int getQuantity() { return quantity; }

    public synchronized void increaseStock(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Increase amount must be >= 0");
        this.quantity += amount;
    }

    public synchronized void decreaseStock(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Decrease amount must be >= 0");
        if (this.quantity < amount) throw new InsufficientStockException("Not enough stock for " + name);
        this.quantity -= amount;
    }

    public String getCategory() { return category; }
    public Supplier getSupplier() { return supplier; }
    public void setSupplier(Supplier s) { this.supplier = s; }

    @Override
    public String toString() {
        return String.format("%s | id=%s | cat=%s | price=%.2f | qty=%d | supplier=%s",
                name, id.toString(), category, price, quantity, supplier==null?"-":supplier.getName());
    }
}
