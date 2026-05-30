package com.debelen.vibecheck.models;

import com.google.firebase.database.IgnoreExtraProperties;

import java.io.Serializable;
import java.util.List;

/**
 * Poll
 * -----
 * Represents a single poll stored in Firebase Realtime Database
 * under the "polls" node.
 *
 * Implements Serializable so it can be passed between Activities
 * using Intent.putExtra() / getSerializableExtra().
 *
 * @IgnoreExtraProperties tells Firebase not to crash if the database
 * contains extra fields (e.g. votes, voteCounts added at runtime).
 */
@IgnoreExtraProperties
public class Poll implements Serializable {

    // serialVersionUID is required best practice for Serializable classes
    private static final long serialVersionUID = 1L;

    private String pollId;        // 6-digit code (also the Firebase key)
    private String title;         // Poll question / title
    private String type;          // Template type (meeting_scheduler, etc.)
    private String status;        // "open" or "closed"
    private boolean anonymous;    // true = responses are anonymous
    private String creatorId;     // UID of the user who created the poll
    private long createdAt;       // Creation time (milliseconds)
    private List<String> options; // The list of answer options

    /** Empty constructor — REQUIRED by Firebase. */
    public Poll() {
    }

    /** Full constructor — used in CreatePollActivity. */
    public Poll(String pollId, String title, String type, String status,
                boolean anonymous, String creatorId, long createdAt,
                List<String> options) {
        this.pollId = pollId;
        this.title = title;
        this.type = type;
        this.status = status;
        this.anonymous = anonymous;
        this.creatorId = creatorId;
        this.createdAt = createdAt;
        this.options = options;
    }

    // ----- Getters and Setters -----

    public String getPollId() { return pollId; }
    public void setPollId(String pollId) { this.pollId = pollId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isAnonymous() { return anonymous; }
    public void setAnonymous(boolean anonymous) { this.anonymous = anonymous; }

    public String getCreatorId() { return creatorId; }
    public void setCreatorId(String creatorId) { this.creatorId = creatorId; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
}