package model;

/**
 * Common contract for domain entities that have a numeric primary key ID.
 * Used with generic utilities and HashMap-based lookups.
 */
public interface Identifiable {
    int getId();
}
