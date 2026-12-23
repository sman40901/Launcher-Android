package com.android.launcher3.celllayout;

import com.android.launcher3.LauncherSettings.Favorites;
import com.android.launcher3.model.data.ItemInfo;

import app.lawnchair.homesteps.HomeSteps;

/**
 * Keeps dock widgets on the screen when the dock is a single column at the side.
 *
 * <p>The size of a widget is always stored for the dock at the bottom, where a widget can be
 * several columns wide. When the dock is at the side, the same widget is shown over as many rows.
 */
public final class DockWidgetSpans {

    private DockWidgetSpans() { }

    /** Whether the item is shown along the side dock instead of across it. */
    public static boolean isTurned(ItemInfo info, boolean verticalDock) {
        return verticalDock && info.container == Favorites.CONTAINER_HOTSEAT
                && HomeSteps.wholeCells(info.spanX) > 1;
    }

    public static int shownSpanX(ItemInfo info, boolean verticalDock) {
        return isTurned(info, verticalDock) ? 1 : inLayout(info, info.spanX);
    }

    public static int shownSpanY(ItemInfo info, boolean verticalDock) {
        return inLayout(info, isTurned(info, verticalDock) ? info.spanX : info.spanY);
    }

    /** Only home screen pages are laid out in steps, the dock is in whole cells. */
    private static int inLayout(ItemInfo info, int span) {
        return info.container == Favorites.CONTAINER_DESKTOP ? span : HomeSteps.wholeCells(span);
    }

    /** Side docks are filled from the bottom up, so the top row is the one furthest along. */
    public static int shownTopRow(ItemInfo info, boolean verticalDock, int firstRow) {
        return isTurned(info, verticalDock)
                ? Math.max(0, firstRow - HomeSteps.wholeCells(info.spanX) + 1) : firstRow;
    }
}
