package com.android.launcher3.dock;

/**
 * How places on the dock pages are numbered.
 *
 * <p>The database stores a single number for an item in the dock. With several pages the numbering
 * goes on: the first place of the second page follows the last place of the first page. The numbers
 * of the first page are the same as without pages, so existing layouts and backups stay valid.
 */
public final class DockPositions {

    /** Items are kept for this many pages, even if fewer pages are shown. */
    public static final int MAX_PAGES = 5;

    /** What the first page has always been called in the view hierarchy. */
    private static final int FIRST_PAGE_ID = -1;
    private static final int OTHER_PAGES_ID = -1000;

    private DockPositions() { }

    /** Id of a page of the dock, for code that identifies screens by a number. */
    public static int idForPage(int page) {
        return page == 0 ? FIRST_PAGE_ID : OTHER_PAGES_ID - page;
    }

    /**
     * Page for a screen number, which is either an id from {@link #idForPage} or a stored place.
     */
    public static int pageOf(int screenId, int placesPerPage) {
        if (screenId >= 0) {
            return placesPerPage > 0 ? screenId / placesPerPage : 0;
        }
        return screenId < OTHER_PAGES_ID ? OTHER_PAGES_ID - screenId : 0;
    }

    /** Position inside its page for a stored place. */
    public static int placeOnPage(int storedPlace, int placesPerPage) {
        return placesPerPage > 0 && storedPlace >= 0 ? storedPlace % placesPerPage : storedPlace;
    }

    /** The number that is stored for a place on a page. */
    public static int storedPlace(int page, int placeOnPage, int placesPerPage) {
        return page * Math.max(0, placesPerPage) + placeOnPage;
    }
}
