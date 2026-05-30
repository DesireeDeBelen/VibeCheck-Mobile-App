package com.debelen.vibecheck.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public final class PollTemplates {

    private PollTemplates() {
    }


    public static class Template {
        public final String type;            // one of Constants.TYPE_*
        public final String title;           // starting poll title
        public final List<String> options;   // starting options

        public Template(String type, String title, List<String> options) {
            this.type = type;
            this.title = title;
            this.options = options;
        }
    }

    /** Template for scheduling a meeting. */
    public static Template meetingScheduler() {
        return new Template(
                Constants.TYPE_MEETING,
                "When should we meet?",
                new ArrayList<>(Arrays.asList(
                        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")));
    }

    /** Template for picking a project topic. */
    public static Template projectPicker() {
        return new Template(
                Constants.TYPE_PROJECT,
                "Which project topic should we pick?",
                new ArrayList<>(Arrays.asList("Topic A", "Topic B", "Topic C")));
    }

    /** Template for a quick mood / vibe check. */
    public static Template vibeCheck() {
        return new Template(
                Constants.TYPE_VIBE,
                "How are you feeling about this?",
                new ArrayList<>(Arrays.asList(
                        "Confident", "Okay", "Confused", "Overwhelmed")));
    }

    /** A blank poll: no title and two empty option rows. */
    public static Template custom() {
        return new Template(
                Constants.TYPE_CUSTOM,
                "",
                new ArrayList<>(Arrays.asList("", "")));
    }
}