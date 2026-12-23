package com.android.launcher3.dock;

import java.util.Arrays;

/** Finds new places for the items of the dock when the number of icons per page changes. */
public final class DockGridMigration {

    private DockGridMigration() { }

    /** An item to place. The new place is written to {@link #place}, or -1 if there is none. */
    public static class Item {
        public int place;
        public int span;

        public Item(int place, int span) {
            this.place = place;
            this.span = Math.max(1, span);
        }
    }

    /**
     * Keeps every item on its page if it fits there. What does not fit goes to the first page with
     * enough room, which can be one that is not shown at the moment, so that nothing gets lost.
     *
     * @param items    the items to place, sorted by their old place
     * @param occupied the places that are taken, for all pages
     */
    public static void solve(Item[] items, boolean[] occupied, int oldPageSize, int newPageSize) {
        int pages = occupied.length / newPageSize;
        boolean[] placed = new boolean[items.length];
        for (int i = 0; i < items.length; i++) {
            items[i].span = Math.min(items[i].span, newPageSize);
            int page = Math.min(pages - 1, DockPositions.pageOf(items[i].place, oldPageSize));
            placed[i] = placeOnPage(items[i], occupied, page, newPageSize);
        }
        for (int i = 0; i < items.length; i++) {
            for (int page = 0; page < pages && !placed[i]; page++) {
                placed[i] = placeOnPage(items[i], occupied, page, newPageSize);
            }
            if (!placed[i]) {
                items[i].place = -1;
            }
        }
    }

    private static boolean placeOnPage(Item item, boolean[] occupied, int page, int pageSize) {
        int end = (page + 1) * pageSize;
        for (int start = page * pageSize; start + item.span <= end; start++) {
            if (isFree(occupied, start, item.span)) {
                Arrays.fill(occupied, start, start + item.span, true);
                item.place = start;
                return true;
            }
        }
        return false;
    }

    private static boolean isFree(boolean[] occupied, int start, int span) {
        for (int i = start; i < start + span; i++) {
            if (occupied[i]) {
                return false;
            }
        }
        return true;
    }
}
