package com.ims.util;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

import com.ims.model.Product;
import com.ims.repo.Inventory;
import com.ims.transaction.PurchaseOrder;
import com.ims.transaction.Sale;

/**
 * Generates formatted textual reports for terminal printing.
 */
public class ReportGenerator {
    private static final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private static String truncate(String s, int n) { if (s==null) return ""; return s.length()<=n?s:s.substring(0,n-3)+"..."; }

    public String generateStockReport(Inventory inventory) {
        StringBuilder sb = new StringBuilder();
        sb.append("STOCK REPORT (as of ").append(df.format(new Date())).append(")\n");
        sb.append(String.format("%-36s %-22s %-10s %-8s %-12s\n", "Product ID", "Name", "Category", "Qty", "Price"));
        sb.append("-".repeat(100)).append('\n');
        for (Product p : inventory.findAll()) {
            sb.append(String.format("%-36s %-22s %-10s %-8d %-12.2f\n",
                    p.getId(), truncate(p.getName(),20), truncate(p.getCategory(),10), p.getQuantity(), p.getPrice()));
        }
        sb.append("-".repeat(100)).append('\n');
        sb.append(String.format("Inventory Valuation: %.2f\n", inventory.inventoryValuation()));
        return sb.toString();
    }

    public String generateSalesSummary(List<Sale> sales) {
        StringBuilder sb = new StringBuilder();
        sb.append("SALES SUMMARY\n");
        sb.append(String.format("%-36s %-20s %-10s\n", "Sale ID", "Date", "Total"));
        sb.append("-".repeat(70)).append('\n');
        double grand = 0.0;
        for (Sale s : sales) {
            sb.append(String.format("%-36s %-20s %-10.2f\n", s.getId(), df.format(s.getDate()), s.getTotal()));
            grand += s.getTotal();
        }
        sb.append("-".repeat(70)).append('\n');
        sb.append(String.format("Grand Total: %.2f\n", grand));
        return sb.toString();
    }

    public String generateSalesByProduct(List<Sale> sales, Inventory inventory) {
        Map<UUID, Integer> units = new HashMap<>();
        Map<UUID, Double> revenue = new HashMap<>();
        for (Sale s : sales) {
            s.getItems().forEach((pid, qty) -> {
                units.merge(pid, qty, Integer::sum);
                inventory.findById(pid).ifPresent(p -> revenue.merge(pid, qty * p.getPrice(), Double::sum));
            });
        }
        StringBuilder sb = new StringBuilder();
        sb.append("SALES BY PRODUCT\n");
        sb.append(String.format("%-36s %-25s %-10s %-12s\n", "Product ID", "Name", "Units", "Revenue"));
        sb.append("-".repeat(90)).append('\n');

        List<Map.Entry<UUID,Integer>> sorted = units.entrySet().stream()
                .sorted((a,b)->Integer.compare(b.getValue(), a.getValue()))
                .collect(Collectors.toList());

        for (Map.Entry<UUID,Integer> e : sorted) {
            Product p = inventory.findById(e.getKey()).orElse(null);
            if (p==null) continue;
            sb.append(String.format("%-36s %-25s %-10d %-12.2f\n", p.getId(), truncate(p.getName(),20), e.getValue(), revenue.getOrDefault(e.getKey(), 0.0)));
        }
        return sb.toString();
    }

    public String generateTopSelling(List<Sale> sales, Inventory inventory, int topN) {
        Map<UUID, Integer> units = new HashMap<>();
        for (Sale s : sales) s.getItems().forEach((pid, qty) -> units.merge(pid, qty, Integer::sum));

        List<Map.Entry<UUID,Integer>> sorted = units.entrySet().stream()
                .sorted((a,b)->Integer.compare(b.getValue(), a.getValue()))
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder("TOP SELLING PRODUCTS\n");
        sb.append(String.format("%-36s %-25s %-10s\n", "Product ID", "Name", "Units")).append('\n');
        sb.append("-".repeat(80)).append('\n');

        for (int i=0; i<Math.min(topN, sorted.size()); i++) {
            UUID id = sorted.get(i).getKey(); int u = sorted.get(i).getValue();
            Product p = inventory.findById(id).orElse(null);
            if (p==null) continue;
            sb.append(String.format("%-36s %-25s %-10d\n", p.getId(), truncate(p.getName(),20), u));
        }
        return sb.toString();
    }

    public String generatePurchaseHistory(List<PurchaseOrder> orders) {
        StringBuilder sb = new StringBuilder();
        sb.append("PURCHASE HISTORY\n");
        sb.append(String.format("%-36s %-20s %-10s %-10s\n", "Order ID", "Date", "Status", "TotalQty"));
        sb.append("-".repeat(90)).append('\n');
        for (PurchaseOrder o : orders) {
            int totalQty = o.getItems().values().stream().mapToInt(Integer::intValue).sum();
            sb.append(String.format("%-36s %-20s %-10s %-10d\n", o.getId(), df.format(o.getDate()), o.getStatus(), totalQty));
        }
        return sb.toString();
    }

    public String generateLowStockSuggestions(Inventory inventory, int threshold) {
        List<Product> low = inventory.lowStockReport(threshold);
        if (low.isEmpty()) return "No low-stock products.\n";
        StringBuilder sb = new StringBuilder("LOW STOCK / REORDER SUGGESTIONS\n");
        for (Product p : low) {
            int need = Math.max(0, threshold * 2 - p.getQuantity());
            sb.append(String.format("%s | qty=%d | suggested reorder=%d | supplier=%s\n",
                    p.getName(), p.getQuantity(), need, p.getSupplier() == null ? "-" : p.getSupplier().getName()));
        }
        return sb.toString();
    }
}
