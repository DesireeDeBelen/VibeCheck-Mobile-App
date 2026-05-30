package com.debelen.vibecheck.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.debelen.vibecheck.R;
import com.google.android.material.card.MaterialCardView;


public class HomeActivity extends AppCompatActivity {

    private MaterialCardView cardJoinPoll;
    private MaterialCardView cardCreatePoll;
    private MaterialCardView cardManagePolls;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        cardJoinPoll = findViewById(R.id.cardJoinPoll);
        cardCreatePoll = findViewById(R.id.cardCreatePoll);
        cardManagePolls = findViewById(R.id.cardManagePolls);

        cardJoinPoll.setOnClickListener(v ->
                startActivity(new Intent(this, JoinPollActivity.class)));

        cardCreatePoll.setOnClickListener(v ->
                startActivity(new Intent(this, CreatePollActivity.class)));

        cardManagePolls.setOnClickListener(v ->
                startActivity(new Intent(this, ManagePollsActivity.class)));
    }
}