package com.astrea.feature;

import java.util.LinkedList;

/** Real events from this session, newest first. */
public final class ActivityLog {
    private static final LinkedList<String> ENTRIES = new LinkedList<String>();

    private ActivityLog() {
    }

    public static void add(String entry) {
        ENTRIES.addFirst(entry);
        while (ENTRIES.size() > 5) {
            ENTRIES.removeLast();
        }
    }

    public static Iterable<String> entries() {
        return ENTRIES;
    }
}
