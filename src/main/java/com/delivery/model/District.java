package com.delivery.model;

public class District extends AbstractEntity {
    private final String name;

    public District(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("District name must not be blank");
        }
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return "District[id=" + id + ", name=" + name + "]";
    }
}
