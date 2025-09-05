package com.ims.transaction;

import java.io.Serializable;
import java.util.*;

import com.ims.repo.Inventory;
import com.ims.transaction.Sale;
import com.ims.transaction.PurchaseOrder;

/**
 * Abstract transaction base.
 */
public abstract class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    protected final UUID id = UUID.randomUUID();
    protected final Date date = new Date();
    protected final Map<UUID, Integer> items = new LinkedHashMap<>();

    public UUID getId() { return id; }
    public Date getDate() { return date; }

    public void addItem(UUID productId, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("Qty>0");
        items.merge(productId, qty, Integer::sum);
    }

    public Map<UUID, Integer> getItems() { return Collections.unmodifiableMap(items); }

    public abstract void process(Inventory inventory, List<Sale> salesLog, List<PurchaseOrder> purchaseLog);
}
