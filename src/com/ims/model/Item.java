package com.ims.model;

import java.io.Serializable;
import java.util.UUID;

/**
 * Abstract base class for items.
 */
public abstract class Item implements Serializable {
    private static final long serialVersionUID = 1L;
    protected final UUID id;
    protected String name;

    public Item(String name) {
        this.id = UUID.randomUUID();
        this.name = name;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
