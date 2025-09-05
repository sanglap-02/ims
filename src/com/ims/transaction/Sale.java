package com.ims.transaction;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.ims.model.Product;
import com.ims.repo.Inventory;

/**
 * Sale reduces stock.
 */
public class Sale extends Transaction {
    private static final long serialVersionUID = 1L;
    private double total = 0.0;

    @Override
    public void process(Inventory inventory, List<Sale> salesLog, List<PurchaseOrder> purchaseLog) {
        // validate
        for (Map.Entry<UUID,Integer> e : items.entrySet()) {
            Product p = inventory.findById(e.getKey()).orElseThrow(() -> new IllegalArgumentException("Product not found"));
            if (p.getQuantity() < e.getValue()) throw new IllegalStateException("Not enough stock for " + p.getName());
        }
        // apply
        total = 0.0;
        for (Map.Entry<UUID,Integer> e : items.entrySet()) {
            Product p = inventory.findById(e.getKey()).get();
            inventory.updateStock(p.getId(), -e.getValue());
            total += p.getPrice() * e.getValue();
        }
        salesLog.add(this);
    }

    public double getTotal() { return total; }
}
