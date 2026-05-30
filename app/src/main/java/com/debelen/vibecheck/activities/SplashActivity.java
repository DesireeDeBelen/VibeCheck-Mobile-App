package com.debelen.vibecheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.debelen.vibecheck.R;
import com.google.firebase.auth.FirebaseAuth;


public class SplashActivity extends AppCompatActivity {


    private static final String TAG = "SplashActivity";


    private static final int SPLASH_DELAY = 2000; // 2 seconds

    // Firebase Authentication entry point
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Get the Firebase Auth instance
        firebaseAuth = FirebaseAuth.getInstance();

        // Begin the anonymous sign-in process
        signInAnonymously();
    }


    private void signInAnonymously() {

        // Already signed in? Just continue to Home.
        if (firebaseAuth.getCurrentUser() != null) {
            Log.d(TAG, "User already signed in. UID: "
                    + firebaseAuth.getCurrentUser().getUid());
            goToHome();
            return;
        }


        firebaseAuth.signInAnonymously()
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Anonymous sign-in SUCCESS. UID: "
                                + firebaseAuth.getCurrentUser().getUid());
                    } else {

                        Log.e(TAG, "Anonymous sign-in FAILED", task.getException());
                    }
                    goToHome();
                });
    }


    private void goToHome() {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, HomeActivity.class);
            startActivity(intent);
            finish(); // Remove SplashActivity so "back" won't return to it
        }, SPLASH_DELAY);
    }
}