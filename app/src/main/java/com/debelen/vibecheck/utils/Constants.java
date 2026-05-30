package com.debelen.vibecheck.utils;


public final class Constants {

    public static final String DATABASE_URL =
            "https://vibecheck-polls-default-rtdb.asia-southeast1.firebasedatabase.app";


    // Firebase Realtime Database node names
    public static final String NODE_POLLS = "polls";

    // Poll join code length
    public static final int POLL_CODE_LENGTH = 6;

    // Poll status values
    public static final String STATUS_OPEN = "open";
    public static final String STATUS_CLOSED = "closed";

    // Poll template types
    public static final String TYPE_MEETING = "meeting_scheduler";
    public static final String TYPE_PROJECT = "project_topic";
    public static final String TYPE_VIBE = "vibe_check";
    public static final String TYPE_CUSTOM = "custom";

    // Private constructor prevents this class from being instantiated
    private Constants() {
    }
}