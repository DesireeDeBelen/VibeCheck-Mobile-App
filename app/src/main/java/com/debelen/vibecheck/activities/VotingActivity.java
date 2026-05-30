package com.debelen.vibecheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.adapters.OptionAdapter;
import com.debelen.vibecheck.firebase.FirebaseHelper;
import com.debelen.vibecheck.models.Poll;
import com.debelen.vibecheck.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class VotingActivity extends AppCompatActivity {

    public static final String EXTRA_POLL = "poll";

    // UI references
    private ImageView btnBack;
    private TextView tvPollTitle;
    private TextView tvAnonymousBadge;
    private RecyclerView rvOptions;
    private TextView tvError;
    private ProgressBar submitProgress;
    private MaterialButton btnSubmit;
    private LinearLayout votingSection;
    private LinearLayout confirmedSection;
    private ImageView ivConfirmIcon;
    private TextView tvConfirmTitle;
    private TextView tvConfirmSubtitle;
    private MaterialButton btnViewResults;
    private MaterialButton btnDone;

    private OptionAdapter optionAdapter;
    private Poll currentPoll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voting);

        currentPoll = (Poll) getIntent().getSerializableExtra(EXTRA_POLL);
        if (currentPoll == null) {
            Toast.makeText(this, "Poll data not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Bind views
        btnBack = findViewById(R.id.btnBack);
        tvPollTitle = findViewById(R.id.tvPollTitle);
        tvAnonymousBadge = findViewById(R.id.tvAnonymousBadge);
        rvOptions = findViewById(R.id.rvOptions);
        tvError = findViewById(R.id.tvError);
        submitProgress = findViewById(R.id.submitProgress);
        btnSubmit = findViewById(R.id.btnSubmit);
        votingSection = findViewById(R.id.votingSection);
        confirmedSection = findViewById(R.id.confirmedSection);
        ivConfirmIcon = findViewById(R.id.ivConfirmIcon);
        tvConfirmTitle = findViewById(R.id.tvConfirmTitle);
        tvConfirmSubtitle = findViewById(R.id.tvConfirmSubtitle);
        btnViewResults = findViewById(R.id.btnViewResults); // ← NEW
        btnDone = findViewById(R.id.btnDone);

        // Fill header
        tvPollTitle.setText(currentPoll.getTitle());
        tvAnonymousBadge.setVisibility(currentPoll.isAnonymous() ? View.VISIBLE : View.GONE);

        // Validate options
        List<String> options = currentPoll.getOptions();
        if (options == null || options.isEmpty()) {
            Toast.makeText(this, "This poll has no options.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Set up RecyclerView
        optionAdapter = new OptionAdapter(options, position -> {
            hideError();
            btnSubmit.setEnabled(true);
        });
        rvOptions.setLayoutManager(new LinearLayoutManager(this));
        rvOptions.setNestedScrollingEnabled(false);
        rvOptions.setAdapter(optionAdapter);

        // Button listeners
        btnBack.setOnClickListener(v -> finish());
        btnDone.setOnClickListener(v -> finish());
        btnSubmit.setOnClickListener(v -> attemptSubmitVote());

        // "View Live Results" → open LiveResultsActivity, passing the Poll
        btnViewResults.setOnClickListener(v -> {
            Intent intent = new Intent(this, LiveResultsActivity.class);
            intent.putExtra(LiveResultsActivity.EXTRA_POLL, currentPoll);
            startActivity(intent);
        });

        // Handle closed polls immediately
        if (Constants.STATUS_CLOSED.equals(currentPoll.getStatus())) {
            showConfirmedSection(
                    R.drawable.ic_close,
                    R.color.error,
                    getString(R.string.msg_poll_closed_title),
                    getString(R.string.msg_poll_closed_subtitle));
            return;
        }

        // Check if this user already voted
        checkIfAlreadyVoted();
    }

    private void checkIfAlreadyVoted() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseHelper.getPollRef(currentPoll.getPollId())
                .child("votes")
                .child(user.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            showConfirmedSection(
                                    R.drawable.ic_check_circle,
                                    R.color.primary,
                                    getString(R.string.msg_already_voted_title),
                                    getString(R.string.msg_already_voted_subtitle));
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) { }
                });
    }

    private void attemptSubmitVote() {
        hideError();

        int selectedIndex = optionAdapter.getSelectedPosition();
        if (selectedIndex == -1) {
            showError(getString(R.string.error_select_option));
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showError(getString(R.string.error_not_signed_in));
            return;
        }

        setSubmitLoading(true);
        optionAdapter.setVotingEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("votes/" + user.getUid(), selectedIndex);
        updates.put("voteCounts/" + selectedIndex, ServerValue.increment(1));

        FirebaseHelper.getPollRef(currentPoll.getPollId())
                .updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    setSubmitLoading(false);
                    showConfirmedSection(
                            R.drawable.ic_check_circle,
                            R.color.primary,
                            getString(R.string.msg_vote_submitted_title),
                            getString(R.string.msg_vote_submitted_subtitle));
                })
                .addOnFailureListener(e -> {
                    setSubmitLoading(false);
                    optionAdapter.setVotingEnabled(true);
                    showError(getString(R.string.error_vote_failed));
                });
    }


    private void showConfirmedSection(int iconRes, int iconColorRes,
                                      String title, String subtitle) {
        votingSection.setVisibility(View.GONE);
        confirmedSection.setVisibility(View.VISIBLE);

        ivConfirmIcon.setImageResource(iconRes);
        ivConfirmIcon.setColorFilter(ContextCompat.getColor(this, iconColorRes));
        tvConfirmTitle.setText(title);
        tvConfirmSubtitle.setText(subtitle);

        // Always show the Live Results button once the confirmation screen is visible
        btnViewResults.setVisibility(View.VISIBLE);
    }

    private void setSubmitLoading(boolean loading) {
        submitProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvError.setVisibility(View.GONE);
    }
}