package com.ims.transaction;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.ims.model.Product;
import com.ims.repo.Inventory;

/**
 * Purchase order increases stock.
 */
public class PurchaseOrder extends Transaction {
    private static final long serialVersionUID = 1L;

    public enum Status { PENDING, COMPLETED }
    private Status status = Status.PENDING;

    @Override
    public void process(Inventory inventory, List<Sale> salesLog, List<PurchaseOrder> purchaseLog) {
        for (Map.Entry<UUID,Integer> e : items.entrySet()) {
            Product p = inventory.findById(e.getKey()).orElseThrow(() -> new IllegalArgumentException("Product not found"));
            inventory.updateStock(p.getId(), e.getValue());
        }
        status = Status.COMPLETED;
        purchaseLog.add(this);
    }

    public Status getStatus() { return status; }
}
