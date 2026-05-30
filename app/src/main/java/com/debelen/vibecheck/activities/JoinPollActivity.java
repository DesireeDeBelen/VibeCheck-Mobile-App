package com.debelen.vibecheck.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.firebase.FirebaseHelper;
import com.debelen.vibecheck.models.Poll;
import com.debelen.vibecheck.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;


public class JoinPollActivity extends AppCompatActivity {

    private ImageView btnBack;
    private EditText etCode;
    private TextView tvError;
    private MaterialButton btnJoin;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join_poll);

        btnBack = findViewById(R.id.btnBack);
        etCode = findViewById(R.id.etCode);
        tvError = findViewById(R.id.tvError);
        btnJoin = findViewById(R.id.btnJoin);
        progressBar = findViewById(R.id.progressBar);

        btnBack.setOnClickListener(v -> finish());
        btnJoin.setOnClickListener(v -> attemptJoinPoll());

        etCode.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptJoinPoll();
                return true;
            }
            return false;
        });
    }

    private void attemptJoinPoll() {
        hideError();
        String code = etCode.getText().toString().trim();

        if (TextUtils.isEmpty(code)) {
            showError(getString(R.string.error_empty_code));
            return;
        }
        if (code.length() != Constants.POLL_CODE_LENGTH) {
            showError(getString(R.string.error_invalid_length));
            return;
        }

        setLoading(true);
        FirebaseHelper.getPollRef(code)
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        setLoading(false);

                        if (!snapshot.exists()) {
                            showError(getString(R.string.error_poll_not_found));
                            return;
                        }

                        Poll poll = snapshot.getValue(Poll.class);
                        if (poll == null) {
                            showError(getString(R.string.error_read_failed));
                            return;
                        }

                        if (Constants.STATUS_CLOSED.equals(poll.getStatus())) {
                            showError(getString(R.string.error_poll_closed));
                            return;
                        }

                        onPollFound(poll);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        setLoading(false);
                        showError(getString(R.string.error_connection));
                    }
                });
    }


    private void onPollFound(Poll poll) {
        Intent intent = new Intent(this, VotingActivity.class);
        intent.putExtra(VotingActivity.EXTRA_POLL, poll);
        startActivity(intent);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnJoin.setEnabled(!loading);
        etCode.setEnabled(!loading);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvError.setVisibility(View.GONE);
    }
}