package com.ims.model;

import java.io.Serializable;
import java.util.UUID;

public class Supplier implements Serializable {
    private static final long serialVersionUID = 1L;
    private final UUID id = UUID.randomUUID();
    private final String name;
    private final String contact;

    public Supplier(String name, String contact) {
        this.name = name;
        this.contact = contact;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getContact() { return contact; }

    @Override
    public String toString() {
        return String.format("%s (id=%s, contact=%s)", name, id, contact);
    }
}
