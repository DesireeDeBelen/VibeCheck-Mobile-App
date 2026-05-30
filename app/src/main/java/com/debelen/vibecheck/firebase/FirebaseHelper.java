package com.debelen.vibecheck.firebase;

import com.debelen.vibecheck.utils.Constants;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;


public final class FirebaseHelper {

    private FirebaseHelper() {
    }

    /** Root of the database (uses the explicit URL from Constants). */
    public static DatabaseReference getDatabaseRef() {
        return FirebaseDatabase.getInstance(Constants.DATABASE_URL).getReference();
    }

    /** Reference to the "polls" node. */
    public static DatabaseReference getPollsRef() {
        return getDatabaseRef().child(Constants.NODE_POLLS);
    }

    /** Reference to a single poll by its 6-digit code. */
    public static DatabaseReference getPollRef(String pollId) {
        return getPollsRef().child(pollId);
    }


    public static Query getPollsByCreator(String creatorId) {
        return getPollsRef()
                .orderByChild("creatorId")
                .equalTo(creatorId);
    }
}