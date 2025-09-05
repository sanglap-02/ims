package com.ims.app;

import java.io.*;
import java.util.*;

import com.ims.model.Product;
import com.ims.model.Supplier;
import com.ims.repo.Inventory;
import com.ims.transaction.PurchaseOrder;
import com.ims.transaction.Sale;
import com.ims.transaction.Transaction;
import com.ims.util.ReportGenerator;

/**
 * Main terminal app. Keeps the code intentionally straightforward for demo.
 */
public class IMSApp {
    private static final Scanner scanner = new Scanner(System.in);
    private final Inventory inventory = new Inventory();
    private final List<Sale> salesLog = new ArrayList<>();
    private final List<PurchaseOrder> purchaseLog = new ArrayList<>();
    private final ReportGenerator reports = new ReportGenerator();
    private final Deque<Transaction> undoStack = new ArrayDeque<>();
    private final Map<String, Supplier> suppliers = new HashMap<>();

    public static void main(String[] args) {
        IMSApp app = new IMSApp();
        app.seedSampleData();
        app.run();
    }

    private void seedSampleData() {
        Supplier s1 = new Supplier("Acme Supplies", "acme@example.com"); suppliers.put(s1.getName().toLowerCase(), s1);
        Supplier s2 = new Supplier("GadgetCo", "sales@gadgetco.com"); suppliers.put(s2.getName().toLowerCase(), s2);
        Product p1 = new Product("USB-C Cable", 7.99, 50, "cables", s1);
        Product p2 = new Product("Wireless Mouse", 19.99, 30, "peripherals", s2);
        Product p3 = new Product("Mechanical Keyboard", 79.99, 10, "peripherals", s2);
        inventory.save(p1); inventory.save(p2); inventory.save(p3);
    }

    private void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1": handleAddProduct(); break;
                    case "2": handleListProducts(); break;
                    case "3": handleSearch(); break;
                    case "4": handleUpdatePrice(); break;
                    case "5": handleSale(); break;
                    case "6": handleRestock(); break;
                    case "7": handleReportsMenu(); break;
                    case "8": handleLowStock(); break;
                    case "9": handleUndo(); break;
                    case "10": handleSaveState(); break;
                    case "11": handleLoadState(); break;
                    case "12": handleRemoveProduct(); break;
                    case "13": running = false; System.out.println("Exiting. Goodbye!"); break;
                    default: System.out.println("Unknown choice. Try again.");
                }
            } catch (Exception ex) {
                System.out.println("ERROR: " + ex.getMessage());
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("=== Inventory Management System (IMS) - Enhanced ===");
        System.out.println("1) Add product");
        System.out.println("2) List products");
        System.out.println("3) Search products");
        System.out.println("4) Update product price");
        System.out.println("5) Process sale");
        System.out.println("6) Create purchase order / Restock");
        System.out.println("7) Reports");
        System.out.println("8) Low-stock & reorder suggestions");
        System.out.println("9) Undo last transaction");
        System.out.println("10) Save state to file");
        System.out.println("11) Load state from file");
        System.out.println("12) Remove product");
        System.out.println("13) Exit");
        System.out.print("Choose an option: ");
    }

    private void handleAddProduct() {
        System.out.print("Product name: "); String name = scanner.nextLine().trim();
        System.out.print("Category: "); String cat = scanner.nextLine().trim();
        System.out.print("Price: "); double price = Double.parseDouble(scanner.nextLine().trim());
        System.out.print("Initial quantity: "); int qty = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Supplier name (optional): "); String sname = scanner.nextLine().trim();
        Supplier sup = null;
        if (!sname.isEmpty()) {
            sup = suppliers.get(sname.toLowerCase());
            if (sup == null) { System.out.print("Supplier contact: "); String sc = scanner.nextLine().trim(); sup = new Supplier(sname, sc); suppliers.put(sname.toLowerCase(), sup); }
        }
        Product p = new Product(name, price, qty, cat, sup); inventory.save(p); System.out.println("Added: " + p);
    }

    private void handleListProducts() {
        List<Product> all = inventory.findAll();
        if (all.isEmpty()) { System.out.println("No products."); return; }
        for (Product p : all) System.out.println(p);
    }

    private void handleSearch() {
        System.out.print("Search by (1) name (2) category: "); String c = scanner.nextLine().trim();
        if (c.equals("1")) {
            System.out.print("Enter name term: "); String term = scanner.nextLine().trim();
            List<Product> res = inventory.findByName(term); res.forEach(System.out::println);
        } else {
            System.out.print("Enter category: "); String cat = scanner.nextLine().trim();
            List<Product> res = inventory.findByCategory(cat); res.forEach(System.out::println);
        }
    }

    private void handleUpdatePrice() {
        try {
            System.out.print("Enter product id: "); UUID id = UUID.fromString(scanner.nextLine().trim());
            Product p = inventory.findById(id).orElseThrow(() -> new NoSuchElementException("Product not found"));
            System.out.print("New price: "); double np = Double.parseDouble(scanner.nextLine().trim());
            p.setPrice(np); System.out.println("Price updated: " + p);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID format.");
        }
    }

    private void handleSale() {
        Sale sale = new Sale();
        while (true) {
            System.out.print("Enter product id (or 'done'): "); String line = scanner.nextLine().trim(); if (line.equalsIgnoreCase("done")) break;
            try {
                UUID pid = UUID.fromString(line);
                Product p = inventory.findById(pid).orElseThrow(() -> new NoSuchElementException("Product not found"));
                System.out.print("Quantity: "); int qty = Integer.parseInt(scanner.nextLine().trim());
                sale.addItem(pid, qty); System.out.println(String.format("Added %d x %s", qty, p.getName()));
            } catch (IllegalArgumentException ex) {
                System.out.println("Bad UUID or number. Try again.");
            }
        }
        sale.process(inventory, salesLog, purchaseLog);
        undoStack.push(sale);
        System.out.println(String.format("Sale processed (id=%s). Total: %.2f", sale.getId(), sale.getTotal()));
    }

    private void handleRestock() {
        PurchaseOrder po = new PurchaseOrder();
        while (true) {
            System.out.print("Enter product id to restock (or 'done'): "); String line = scanner.nextLine().trim(); if (line.equalsIgnoreCase("done")) break;
            try {
                UUID pid = UUID.fromString(line);
                Product p = inventory.findById(pid).orElseThrow(() -> new NoSuchElementException("Product not found"));
                System.out.print("Quantity to add: "); int qty = Integer.parseInt(scanner.nextLine().trim());
                po.addItem(pid, qty); System.out.println(String.format("Will add %d x %s", qty, p.getName()));
            } catch (IllegalArgumentException ex) {
                System.out.println("Bad UUID or number. Try again.");
            }
        }
        po.process(inventory, salesLog, purchaseLog);
        undoStack.push(po);
        System.out.println(String.format("Purchase Order processed (id=%s). Status: %s", po.getId(), po.getStatus()));
    }

    private void handleReportsMenu() {
        System.out.println("Reports:\n1) Stock report\n2) Sales summary\n3) Sales by product\n4) Top selling\n5) Purchase history\nChoose: ");
        String ch = scanner.nextLine().trim();
        switch (ch) {
            case "1": System.out.println(reports.generateStockReport(inventory)); break;
            case "2": System.out.println(reports.generateSalesSummary(salesLog)); break;
            case "3": System.out.println(reports.generateSalesByProduct(salesLog, inventory)); break;
            case "4": System.out.print("Top N: "); int n = Integer.parseInt(scanner.nextLine().trim()); System.out.println(reports.generateTopSelling(salesLog, inventory, n)); break;
            case "5": System.out.println(reports.generatePurchaseHistory(purchaseLog)); break;
            default: System.out.println("Unknown report.");
        }
    }

    private void handleLowStock() {
        System.out.print("Threshold (e.g., 5): "); int th = Integer.parseInt(scanner.nextLine().trim());
        System.out.println(reports.generateLowStockSuggestions(inventory, th));
    }

    private void handleUndo() {
        if (undoStack.isEmpty()) { System.out.println("Nothing to undo."); return; }
        Transaction t = undoStack.pop();
        if (t instanceof Sale) {
            t.getItems().forEach((pid, qty) -> inventory.updateStock(pid, qty));
            salesLog.remove(t);
            System.out.println("Undid sale: " + t.getId());
        } else if (t instanceof PurchaseOrder) {
            t.getItems().forEach((pid, qty) -> inventory.updateStock(pid, -qty));
            purchaseLog.remove(t);
            System.out.println("Undid purchase order: " + t.getId());
        } else {
            System.out.println("Unknown transaction type.");
        }
    }

    private void handleSaveState() {
        System.out.print("Filename to save state (e.g., ims-state.dat): "); String fn = scanner.nextLine().trim();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(fn))) {
            oos.writeObject(inventory);
            oos.writeObject(salesLog);
            oos.writeObject(purchaseLog);
            oos.writeObject(suppliers);
            System.out.println("State saved to " + fn);
        } catch (IOException e) { System.out.println("Save failed: " + e.getMessage()); }
    }

    @SuppressWarnings("unchecked")
    private void handleLoadState() {
        System.out.print("Filename to load state (e.g., ims-state.dat): "); String fn = scanner.nextLine().trim();
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(fn))) {
            Inventory inv = (Inventory) ois.readObject();
            List<Sale> sals = (List<Sale>) ois.readObject();
            List<PurchaseOrder> pos = (List<PurchaseOrder>) ois.readObject();
            Map<String,Supplier> sups = (Map<String,Supplier>) ois.readObject();
            // replace current state
            copyInventory(inv);
            salesLog.clear(); salesLog.addAll(sals);
            purchaseLog.clear(); purchaseLog.addAll(pos);
            suppliers.clear(); suppliers.putAll(sups);
            undoStack.clear();
            System.out.println("State loaded from " + fn);
        } catch (Exception e) { System.out.println("Load failed: " + e.getMessage()); }
    }

    private void copyInventory(Inventory inv) {
        for (Product p : new ArrayList<>(inventory.findAll())) inventory.remove(p.getId());
        for (Product p : inv.findAll()) inventory.save(p);
    }

    private void handleRemoveProduct() {
        try {
            System.out.print("Enter product id to remove: "); UUID id = UUID.fromString(scanner.nextLine().trim());
            inventory.remove(id); System.out.println("Removed: " + id);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID format.");
        }
    }
}
