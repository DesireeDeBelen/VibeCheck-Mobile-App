package com.debelen.vibecheck.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.firebase.FirebaseHelper;
import com.debelen.vibecheck.models.Poll;
import com.debelen.vibecheck.utils.Constants;
import com.debelen.vibecheck.utils.PollTemplates;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class CreatePollActivity extends AppCompatActivity {

    // Limits and settings
    private static final int MIN_OPTIONS = 2;
    private static final int MAX_OPTIONS = 8;
    private static final int MAX_CODE_ATTEMPTS = 5; // retries if a code collides

    // UI references
    private ImageView btnBack;
    private EditText etTitle;
    private LinearLayout optionsContainer;
    private MaterialButton btnAddOption;
    private MaterialButton btnCreate;
    private MaterialSwitch switchAnonymous;
    private TextView tvError;
    private ProgressBar progressBar;
    private MaterialCardView templateMeeting, templateProject, templateVibe, templateCustom;

    // Helpers
    private LayoutInflater inflater;
    private final Random random = new Random();

    // Tracks which template type the poll currently is (default: custom)
    private String currentType = Constants.TYPE_CUSTOM;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_poll);
        inflater = LayoutInflater.from(this);

        // Connect Java variables to the XML views
        btnBack = findViewById(R.id.btnBack);
        etTitle = findViewById(R.id.etTitle);
        optionsContainer = findViewById(R.id.optionsContainer);
        btnAddOption = findViewById(R.id.btnAddOption);
        btnCreate = findViewById(R.id.btnCreate);
        switchAnonymous = findViewById(R.id.switchAnonymous);
        tvError = findViewById(R.id.tvError);
        progressBar = findViewById(R.id.progressBar);
        templateMeeting = findViewById(R.id.templateMeeting);
        templateProject = findViewById(R.id.templateProject);
        templateVibe = findViewById(R.id.templateVibe);
        templateCustom = findViewById(R.id.templateCustom);

        // Back arrow
        btnBack.setOnClickListener(v -> finish());


        btnAddOption.setOnClickListener(v -> {
            if (optionsContainer.getChildCount() >= MAX_OPTIONS) {
                Toast.makeText(this, R.string.toast_max_options, Toast.LENGTH_SHORT).show();
            } else {
                addOptionRow("");
            }
        });


        btnCreate.setOnClickListener(v -> attemptCreatePoll());


        templateMeeting.setOnClickListener(v -> applyTemplate(PollTemplates.meetingScheduler()));
        templateProject.setOnClickListener(v -> applyTemplate(PollTemplates.projectPicker()));
        templateVibe.setOnClickListener(v -> applyTemplate(PollTemplates.vibeCheck()));
        templateCustom.setOnClickListener(v -> applyTemplate(PollTemplates.custom()));


        applyTemplate(PollTemplates.custom());
    }


    private void applyTemplate(PollTemplates.Template template) {
        currentType = template.type;
        etTitle.setText(template.title);

        // Rebuild the option rows from the template
        optionsContainer.removeAllViews();
        for (String option : template.options) {
            addOptionRow(option);
        }
        hideError();
    }


    private void addOptionRow(String text) {

        final View row = inflater.inflate(R.layout.item_option_input, optionsContainer, false);

        EditText etOption = row.findViewById(R.id.etOption);
        ImageView btnRemove = row.findViewById(R.id.btnRemoveOption);

        etOption.setText(text);


        btnRemove.setOnClickListener(v -> {
            if (optionsContainer.getChildCount() <= MIN_OPTIONS) {
                Toast.makeText(this, R.string.toast_min_options, Toast.LENGTH_SHORT).show();
            } else {
                optionsContainer.removeView(row);
            }
        });

        optionsContainer.addView(row);
    }


    private List<String> collectOptions() {
        List<String> options = new ArrayList<>();
        for (int i = 0; i < optionsContainer.getChildCount(); i++) {
            View row = optionsContainer.getChildAt(i);
            EditText etOption = row.findViewById(R.id.etOption);
            String text = etOption.getText().toString().trim();
            if (!text.isEmpty()) {
                options.add(text);
            }
        }
        return options;
    }


    private void attemptCreatePoll() {
        hideError();

        // --- Validation ---
        String title = etTitle.getText().toString().trim();
        if (title.isEmpty()) {
            showError(getString(R.string.error_title_required));
            return;
        }

        List<String> options = collectOptions();
        if (options.size() < MIN_OPTIONS) {
            showError(getString(R.string.error_min_options));
            return;
        }


        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showError(getString(R.string.error_not_signed_in));
            return;
        }


        setLoading(true);
        generateUniqueCodeAndSave(title, options, user.getUid(), 1);
    }


    private void generateUniqueCodeAndSave(final String title, final List<String> options,
                                           final String creatorId, final int attempt) {


        final String code = String.valueOf(100000 + random.nextInt(900000));

        FirebaseHelper.getPollRef(code)
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {

                            if (attempt < MAX_CODE_ATTEMPTS) {
                                generateUniqueCodeAndSave(title, options, creatorId, attempt + 1);
                            } else {
                                setLoading(false);
                                showError(getString(R.string.error_code_generation));
                            }
                        } else {

                            savePoll(code, title, options, creatorId);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        setLoading(false);
                        showError(getString(R.string.error_connection));
                    }
                });
    }


    private void savePoll(final String code, String title,
                          List<String> options, String creatorId) {

        Poll poll = new Poll(
                code,                          // pollId
                title,                         // title
                currentType,                   // type (template type or custom)
                Constants.STATUS_OPEN,         // new polls start open
                switchAnonymous.isChecked(),   // anonymous on/off
                creatorId,                     // creator's UID
                System.currentTimeMillis(),    // createdAt
                options                        // option list
        );

        FirebaseHelper.getPollRef(code).setValue(poll)
                .addOnSuccessListener(unused -> {
                    setLoading(false);
                    showPollCreatedDialog(code);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    showError(getString(R.string.error_save_failed));
                });
    }


    private void showPollCreatedDialog(final String code) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.poll_created_title))
                .setMessage("Share this 6-digit code so others can join:\n\n" + code)
                .setCancelable(false)

                .setPositiveButton(getString(R.string.btn_copy_done), (dialog, which) -> {
                    copyToClipboard(code);
                    finish();
                })

                .setNegativeButton(getString(R.string.btn_done), (dialog, which) -> finish())
                .show();
    }


    private void copyToClipboard(String code) {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("VibeCheck Poll Code", code));
            Toast.makeText(this, R.string.toast_code_copied, Toast.LENGTH_SHORT).show();
        }
    }


    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnCreate.setEnabled(!loading);
        btnAddOption.setEnabled(!loading);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvError.setVisibility(View.GONE);
    }
}