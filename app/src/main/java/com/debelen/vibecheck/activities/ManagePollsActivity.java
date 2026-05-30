package com.debelen.vibecheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.adapters.PollManageAdapter;
import com.debelen.vibecheck.firebase.FirebaseHelper;
import com.debelen.vibecheck.models.Poll;
import com.debelen.vibecheck.utils.Constants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ManagePollsActivity
 * --------------------
 * Shows all polls created by the current user and lets them
 * open, close, reset, or generate a report for each one.
 */
public class ManagePollsActivity extends AppCompatActivity {

    private ImageView btnBack;
    private ProgressBar loadingProgress;
    private TextView tvEmpty;
    private RecyclerView rvMyPolls;

    private PollManageAdapter adapter;
    private final List<Poll> pollList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_polls);

        btnBack = findViewById(R.id.btnBack);
        loadingProgress = findViewById(R.id.loadingProgress);
        tvEmpty = findViewById(R.id.tvEmpty);
        rvMyPolls = findViewById(R.id.rvMyPolls);

        btnBack.setOnClickListener(v -> finish());

        adapter = new PollManageAdapter(pollList, new PollManageAdapter.OnPollActionListener() {
            @Override public void onOpenPoll(Poll poll) { performOpenPoll(poll); }
            @Override public void onClosePoll(Poll poll) { performClosePoll(poll); }
            @Override public void onResetPoll(Poll poll) { showResetConfirmation(poll); }


            @Override public void onGenerateReport(Poll poll) {
                Intent intent = new Intent(ManagePollsActivity.this, ReportActivity.class);
                intent.putExtra(ReportActivity.EXTRA_POLL, poll);
                startActivity(intent);
            }
        });

        rvMyPolls.setLayoutManager(new LinearLayoutManager(this));
        rvMyPolls.setAdapter(adapter);

        loadMyPolls();
    }

    private void loadMyPolls() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            loadingProgress.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        FirebaseHelper.getPollsByCreator(user.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        loadingProgress.setVisibility(View.GONE);
                        pollList.clear();

                        for (DataSnapshot child : snapshot.getChildren()) {
                            Poll poll = child.getValue(Poll.class);
                            if (poll != null) {
                                if (poll.getPollId() == null || poll.getPollId().isEmpty()) {
                                    poll.setPollId(child.getKey());
                                }
                                pollList.add(poll);
                            }
                        }

                        if (pollList.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            rvMyPolls.setVisibility(View.GONE);
                        } else {
                            pollList.sort((a, b) ->
                                    Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                            adapter.notifyDataSetChanged();
                            tvEmpty.setVisibility(View.GONE);
                            rvMyPolls.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        loadingProgress.setVisibility(View.GONE);
                        Toast.makeText(ManagePollsActivity.this,
                                R.string.error_connection, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void performOpenPoll(final Poll poll) {
        FirebaseHelper.getPollRef(poll.getPollId()).child("status")
                .setValue(Constants.STATUS_OPEN)
                .addOnSuccessListener(unused -> {
                    poll.setStatus(Constants.STATUS_OPEN);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, R.string.toast_poll_opened, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, R.string.toast_action_failed, Toast.LENGTH_SHORT).show());
    }

    private void performClosePoll(final Poll poll) {
        FirebaseHelper.getPollRef(poll.getPollId()).child("status")
                .setValue(Constants.STATUS_CLOSED)
                .addOnSuccessListener(unused -> {
                    poll.setStatus(Constants.STATUS_CLOSED);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, R.string.toast_poll_closed, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, R.string.toast_action_failed, Toast.LENGTH_SHORT).show());
    }

    private void showResetConfirmation(final Poll poll) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_poll_title)
                .setMessage(R.string.reset_poll_message)
                .setPositiveButton(R.string.btn_reset_confirm, (d, w) -> performResetPoll(poll))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void performResetPoll(final Poll poll) {
        Map<String, Object> resetData = new HashMap<>();
        resetData.put("status", Constants.STATUS_OPEN);
        resetData.put("votes", null);
        resetData.put("voteCounts", null);

        FirebaseHelper.getPollRef(poll.getPollId()).updateChildren(resetData)
                .addOnSuccessListener(unused -> {
                    poll.setStatus(Constants.STATUS_OPEN);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, R.string.toast_poll_reset, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, R.string.toast_action_failed, Toast.LENGTH_SHORT).show());
    }
}