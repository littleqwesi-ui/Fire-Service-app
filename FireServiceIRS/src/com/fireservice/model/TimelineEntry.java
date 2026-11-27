package com.fireservice.model;

import java.time.LocalDateTime;

/** One line in an incident's log: when, who, what. */
public class TimelineEntry {
    private final LocalDateTime time;
    private final String user;
    private final String text;

    public TimelineEntry(LocalDateTime time, String user, String text) {
        this.time = time;
        this.user = user;
        this.text = text;
    }

    public LocalDateTime getTime() { return time; }
    public String getUser() { return user; }
    public String getText() { return text; }
}
