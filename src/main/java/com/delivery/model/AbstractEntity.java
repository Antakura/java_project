package com.delivery.model;

public abstract class AbstractEntity {
    protected long id;

    public long getId() {
        return id;
    }

    public void assignId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException(getClass().getSimpleName() + " already has an id: " + this.id);
        }
        this.id = id;
    }
}
