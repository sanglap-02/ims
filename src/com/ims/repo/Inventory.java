package com.ims.repo;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

import com.ims.model.Product;

/**
 * Inventory repository implementation.
 */
public class Inventory implements Repository<Product>, Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<UUID, Product> products = new HashMap<>();

    @Override
    public synchronized void save(Product p) { products.put(p.getId(), p); }

    @Override
    public synchronized Optional<Product> findById(UUID id) { return Optional.ofNullable(products.get(id)); }

    @Override
    public synchronized List<Product> findAll() { return new ArrayList<>(products.values()); }

    @Override
    public synchronized void remove(UUID id) { products.remove(id); }

    public synchronized void updateStock(UUID id, int delta) {
        Product p = products.get(id);
        if (p == null) throw new NoSuchElementException("Product not found: " + id);
        if (delta >= 0) p.increaseStock(delta);
        else p.decreaseStock(-delta);
    }

    public synchronized List<Product> lowStockReport(int threshold) {
        return products.values().stream().filter(p -> p.getQuantity() <= threshold).collect(Collectors.toList());
    }

    public synchronized List<Product> findByName(String term) {
        String t = term.toLowerCase();
        return products.values().stream().filter(p -> p.getName().toLowerCase().contains(t)).collect(Collectors.toList());
    }

    public synchronized List<Product> findByCategory(String category) {
        String c = category.toLowerCase();
        return products.values().stream().filter(p -> p.getCategory()!=null && p.getCategory().toLowerCase().equals(c)).collect(Collectors.toList());
    }

    public synchronized double inventoryValuation() {
        return products.values().stream().mapToDouble(p -> p.getPrice() * p.getQuantity()).sum();
    }
}
