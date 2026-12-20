package com.xxsx.earth.theology;

import java.util.Locale;

/**
 * Standalone quality grade for Earth: Theology sacred items (e.g. Holy Water).
 * Wire-compatible by string id ("crude".."heirloom") with optional earth_lore Grade.
 */
public enum TheologyGrade {
    CRUDE("crude"),
    COMMON("common"),
    FINE("fine"),
    MASTERWORK("masterwork"),
    HEIRLOOM("heirloom");

    private final String id;

    TheologyGrade(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static TheologyGrade byId(String id) {
        if (id == null || id.isBlank()) {
            return COMMON;
        }
        String norm = id.trim().toLowerCase(Locale.ROOT);
        for (TheologyGrade g : values()) {
            if (g.id.equals(norm)) {
                return g;
            }
        }
        return COMMON;
    }

    public TheologyGrade min(TheologyGrade other) {
        if (other == null) {
            return this;
        }
        return this.ordinal() <= other.ordinal() ? this : other;
    }
}
