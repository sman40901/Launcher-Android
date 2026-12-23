package com.android.launcher3.dock;

import android.content.Context;
import android.util.AttributeSet;

import com.android.launcher3.CellLayout;

/**
 * A further page of the dock. The first page is the {@link com.android.launcher3.Hotseat} itself,
 * which also holds these pages.
 */
public class DockPage extends CellLayout {

    public DockPage(Context context, AttributeSet attrs) {
        super(context, attrs);
    }
}
