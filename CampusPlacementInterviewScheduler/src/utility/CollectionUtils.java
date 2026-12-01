package utility;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import model.Identifiable;

/**
 * Generic utility class and methods demonstrating Java Generics,
 * HashMap indexing, and Iterator usage.
 */
public class CollectionUtils {

    private CollectionUtils() {
    }

    /**
     * Generic lookup cache backed by a HashMap for fast ID-based access.
     */
    public static class LookupCache<K, V> {
        private final Map<K, V> cache = new HashMap<>();

        public void put(K key, V value) {
            cache.put(key, value);
        }

        public V get(K key) {
            return cache.get(key);
        }

        public boolean containsKey(K key) {
            return cache.containsKey(key);
        }

        public void clear() {
            cache.clear();
        }

        public int size() {
            return cache.size();
        }

        public Map<K, V> asMap() {
            return cache;
        }
    }

    /**
     * Generic method that converts any List of Identifiable entities into a HashMap keyed by ID.
     */
    public static <T extends Identifiable> Map<Integer, T> indexById(List<T> items) {
        Map<Integer, T> map = new HashMap<>();
        if (items == null) {
            return map;
        }
        Iterator<T> iterator = items.iterator();
        while (iterator.hasNext()) {
            T item = iterator.next();
            map.put(item.getId(), item);
        }
        return map;
    }

    /**
     * Generic method to print any list of domain items cleanly using an Iterator.
     */
    public static <T> void printList(List<T> items, String title) {
        System.out.println("\n--- " + title + " (" + (items == null ? 0 : items.size()) + ") ---");
        if (items == null || items.isEmpty()) {
            System.out.println("  No records found.");
            return;
        }
        Iterator<T> iterator = items.iterator();
        while (iterator.hasNext()) {
            System.out.println("  " + iterator.next());
        }
    }
}
