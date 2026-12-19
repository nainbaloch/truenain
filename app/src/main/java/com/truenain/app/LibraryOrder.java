package com.truenain.app;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * ISSUE A (2026-12-14): Next/Prev run through the whole LIBRARY, in the order the
 * library screen shows (owner request, "Samsung jaisa").
 *
 * Screen order = saved entries (videoLibrary, same order) followed by the device
 * entries (MediaStore scan, newest first) that are not saved. showLibrary() and
 * Next/Prev both take the list from here, so the two can never disagree.
 * Pure functions, no Android imports, so the logic runs on a plain JVM as well.
 */
final class LibraryOrder {
    private LibraryOrder() {}

    /** Screen order: saved (same order) + remaining device entries; each entry once. */
    static <T> ArrayList<T> merge(List<T> saved, List<T> device) {
        ArrayList<T> order = new ArrayList<>(saved.size() + device.size());
        HashSet<String> seen = new HashSet<>((saved.size() + device.size()) * 2 + 1);
        for (T v : saved) if (seen.add(String.valueOf(v))) order.add(v);
        for (T v : device) if (seen.add(String.valueOf(v))) order.add(v);
        return order;
    }

    /**
     * dir = +1 (Next) or -1 (Prev): index of the video one step away from
     * {@code current} inside {@code order}, or -1 when there is no such video
     * (order empty, current not in the order, or already at that end).
     */
    static <T> int step(List<T> order, T current, int dir) {
        if (order.isEmpty()) return -1;
        int pos = order.indexOf(current);
        if (pos < 0) return -1;
        int target = pos + dir;
        return (target < 0 || target >= order.size()) ? -1 : target;
    }
}
