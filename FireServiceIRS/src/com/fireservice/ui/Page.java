package com.fireservice.ui;

/** A screen shown inside the main window. */
public interface Page {
    /** Called every time the page becomes visible, so it can refresh its data. */
    default void onShow() {}
}
