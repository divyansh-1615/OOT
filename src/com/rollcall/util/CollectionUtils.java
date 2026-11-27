package com.rollcall.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Generic utility methods for filtering, sorting, and paginating collections.
 */
public final class CollectionUtils {
    private CollectionUtils() {}

    public static <T> List<T> filterAndSort(List<T> source, Predicate<T> predicate, Comparator<T> comparator) {
        List<T> result = new ArrayList<>();
        for (T item : source) {
            if (predicate == null || predicate.test(item)) {
                result.add(item);
            }
        }
        if (comparator != null) {
            result.sort(comparator);
        }
        return result;
    }

    public static <T> List<T> paginate(List<T> source, int page, int pageSize) {
        if (source == null || source.isEmpty() || pageSize <= 0) {
            return List.of();
        }
        int fromIndex = Math.max(0, (page - 1) * pageSize);
        if (fromIndex >= source.size()) {
            return List.of();
        }
        int toIndex = Math.min(source.size(), fromIndex + pageSize);
        return new ArrayList<>(source.subList(fromIndex, toIndex));
    }
}
