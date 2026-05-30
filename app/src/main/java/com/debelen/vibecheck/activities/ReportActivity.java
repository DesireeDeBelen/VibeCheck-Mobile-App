package com.debelen.vibecheck.activities;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.firebase.FirebaseHelper;
import com.debelen.vibecheck.models.Poll;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * ReportActivity
 * ---------------
 * Fetches the latest vote data from Firebase, shows an on-screen
 * preview of the report, and exports it as a PDF or CSV file.
 *
 * PDF is generated using Android's built-in PdfDocument API (no extra library).
 * CSV is generated with simple string formatting.
 *
 * Files are saved to the app's external Documents folder and shared
 * via FileProvider so the user can send them to any app (email, Drive, etc.).
 */
public class ReportActivity extends AppCompatActivity {

    public static final String EXTRA_POLL = "poll";

    // UI
    private ImageView btnBack;
    private ProgressBar loadingProgress;
    private TextView tvError;
    private LinearLayout contentSection;
    private TextView tvPreviewDate;
    private TextView tvPreviewTitle;
    private TextView tvPreviewCode;
    private TextView tvPreviewStatus;
    private TextView tvPreviewTotalVotes;
    private LinearLayout resultsPreviewContainer;
    private MaterialButton btnExportPdf;
    private MaterialButton btnExportCsv;

    // Data
    private Poll currentPoll;
    private int[] voteCounts;
    private int totalVotes = 0;
    private boolean dataLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        currentPoll = (Poll) getIntent().getSerializableExtra(EXTRA_POLL);

        if (currentPoll == null || currentPoll.getOptions() == null
                || currentPoll.getPollId() == null) {
            Toast.makeText(this, R.string.error_no_data, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Bind views
        btnBack = findViewById(R.id.btnBack);
        loadingProgress = findViewById(R.id.loadingProgress);
        tvError = findViewById(R.id.tvError);
        contentSection = findViewById(R.id.contentSection);
        tvPreviewDate = findViewById(R.id.tvPreviewDate);
        tvPreviewTitle = findViewById(R.id.tvPreviewTitle);
        tvPreviewCode = findViewById(R.id.tvPreviewCode);
        tvPreviewStatus = findViewById(R.id.tvPreviewStatus);
        tvPreviewTotalVotes = findViewById(R.id.tvPreviewTotalVotes);
        resultsPreviewContainer = findViewById(R.id.resultsPreviewContainer);
        btnExportPdf = findViewById(R.id.btnExportPdf);
        btnExportCsv = findViewById(R.id.btnExportCsv);

        btnBack.setOnClickListener(v -> finish());
        btnExportPdf.setOnClickListener(v -> startExport(true));
        btnExportCsv.setOnClickListener(v -> startExport(false));

        voteCounts = new int[currentPoll.getOptions().size()];

        fetchVoteData();
    }


    private void fetchVoteData() {
        FirebaseHelper.getPollRef(currentPoll.getPollId())
                .child("voteCounts")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        loadingProgress.setVisibility(View.GONE);

                        if (snapshot.exists()) {
                            for (DataSnapshot child : snapshot.getChildren()) {
                                try {
                                    int index = Integer.parseInt(child.getKey());
                                    Long value = child.getValue(Long.class);
                                    if (index >= 0 && index < voteCounts.length && value != null) {
                                        voteCounts[index] = value.intValue();
                                    }
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        }

                        totalVotes = 0;
                        for (int c : voteCounts) totalVotes += c;

                        dataLoaded = true;
                        populatePreview();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        loadingProgress.setVisibility(View.GONE);
                        showError(getString(R.string.error_connection));
                    }
                });
    }


    private void populatePreview() {
        List<String> options = currentPoll.getOptions();

        tvPreviewDate.setText(
                getString(R.string.report_generated_prefix) + " " + getFormattedDate());
        tvPreviewTitle.setText(
                currentPoll.getTitle() != null ? currentPoll.getTitle() : "-");
        tvPreviewCode.setText(
                currentPoll.getPollId() != null ? currentPoll.getPollId() : "-");
        tvPreviewStatus.setText(
                currentPoll.getStatus() != null ? currentPoll.getStatus().toUpperCase() : "-");
        tvPreviewTotalVotes.setText(String.valueOf(totalVotes));

        // Build one result row per option
        resultsPreviewContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int i = 0; i < options.size(); i++) {
            View row = inflater.inflate(
                    R.layout.item_report_row, resultsPreviewContainer, false);

            TextView tvOpt = row.findViewById(R.id.tvOptionLabel);
            TextView tvCount = row.findViewById(R.id.tvVoteCount);
            TextView tvPct = row.findViewById(R.id.tvPercentage);

            float pct = totalVotes > 0 ? (voteCounts[i] * 100f / totalVotes) : 0f;
            tvOpt.setText(options.get(i));
            tvCount.setText(String.valueOf(voteCounts[i]));
            tvPct.setText(String.format("%.1f%%", pct));

            resultsPreviewContainer.addView(row);
        }

        contentSection.setVisibility(View.VISIBLE);
    }


    private void startExport(final boolean isPdf) {
        if (!dataLoaded) return;
        btnExportPdf.setEnabled(false);
        btnExportCsv.setEnabled(false);

        new Thread(() -> {
            try {
                final File file = isPdf ? generatePdfFile() : generateCsvFile();
                final String mime = isPdf ? "application/pdf" : "text/csv";
                runOnUiThread(() -> {
                    btnExportPdf.setEnabled(true);
                    btnExportCsv.setEnabled(true);
                    shareFile(file, mime);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnExportPdf.setEnabled(true);
                    btnExportCsv.setEnabled(true);
                    Toast.makeText(this,
                            getString(R.string.error_export) + ": " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }


    private File generatePdfFile() throws IOException {
        List<String> options = currentPoll.getOptions();


        final int PAGE_W = 595;
        final int PAGE_H = 842;
        final int LEFT = 60;
        final int RIGHT = 535;
        final int COL_VOTES = LEFT + 300;
        final int COL_PCT = LEFT + 390;


        final int PRIMARY = 0xFF06302B;
        final int BLACK = 0xFF1A1A1A;
        final int GREY = 0xFF6B6B6B;
        final int LINE = 0xFFDDDDDD;


        Paint titlePaint = makePaint(PRIMARY, 22f, true, Paint.Align.CENTER);
        Paint subtitlePaint = makePaint(PRIMARY, 14f, false, Paint.Align.CENTER);
        Paint datePaint = makePaint(GREY, 11f, false, Paint.Align.CENTER);
        Paint labelPaint = makePaint(GREY, 12f, false, Paint.Align.LEFT);
        Paint valuePaint = makePaint(BLACK, 12f, true, Paint.Align.LEFT);
        Paint sectionPaint = makePaint(PRIMARY, 11f, true, Paint.Align.LEFT);
        Paint colHeaderPaint = makePaint(GREY, 10f, true, Paint.Align.LEFT);
        Paint cellPaint = makePaint(BLACK, 12f, false, Paint.Align.LEFT);
        Paint pctPaint = makePaint(PRIMARY, 12f, true, Paint.Align.LEFT);
        Paint footerPaint = makePaint(GREY, 10f, false, Paint.Align.CENTER);
        Paint linePaint = new Paint();
        linePaint.setColor(LINE);
        linePaint.setStrokeWidth(1f);


        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo =
                new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        float y = 70f;
        int cx = PAGE_W / 2;


        canvas.drawText("VibeCheck", cx, y, titlePaint);
        y += 24f;
        canvas.drawText("Poll Report", cx, y, subtitlePaint);
        y += 18f;
        canvas.drawText(getString(R.string.report_generated_prefix)
                + " " + getFormattedDate(), cx, y, datePaint);
        y += 28f;


        canvas.drawLine(LEFT, y, RIGHT, y, linePaint);
        y += 22f;


        int infoValueX = LEFT + 130;
        y = drawPdfRow(canvas, "Poll Title", truncate(currentPoll.getTitle(), 45),
                y, LEFT, infoValueX, labelPaint, valuePaint);
        y = drawPdfRow(canvas, "Poll Code",
                currentPoll.getPollId() != null ? currentPoll.getPollId() : "-",
                y, LEFT, infoValueX, labelPaint, valuePaint);
        y = drawPdfRow(canvas, "Status",
                currentPoll.getStatus() != null ? currentPoll.getStatus().toUpperCase() : "-",
                y, LEFT, infoValueX, labelPaint, valuePaint);
        y = drawPdfRow(canvas, "Total Votes", String.valueOf(totalVotes),
                y, LEFT, infoValueX, labelPaint, valuePaint);
        y += 12f;


        canvas.drawLine(LEFT, y, RIGHT, y, linePaint);
        y += 22f;


        canvas.drawText("RESULTS", LEFT, y, sectionPaint);
        y += 18f;


        canvas.drawText("OPTION", LEFT, y, colHeaderPaint);
        canvas.drawText("VOTES", COL_VOTES, y, colHeaderPaint);
        canvas.drawText("PERCENTAGE", COL_PCT, y, colHeaderPaint);
        y += 8f;
        canvas.drawLine(LEFT, y, RIGHT, y, linePaint);
        y += 16f;


        for (int i = 0; i < options.size(); i++) {
            float pct = totalVotes > 0 ? (voteCounts[i] * 100f / totalVotes) : 0f;
            canvas.drawText(truncate(options.get(i), 32), LEFT, y, cellPaint);
            canvas.drawText(String.valueOf(voteCounts[i]), COL_VOTES, y, cellPaint);
            canvas.drawText(String.format("%.1f%%", pct), COL_PCT, y, pctPaint);
            y += 20f;
        }


        y += 16f;
        canvas.drawLine(LEFT, y, RIGHT, y, linePaint);
        y += 18f;
        canvas.drawText(getString(R.string.report_footer), cx, y, footerPaint);

        document.finishPage(page);

        // Write the document to a file
        File dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (dir == null) throw new IOException("External storage unavailable.");
        if (!dir.exists()) dir.mkdirs();

        String fileName = "VibeCheck_" + currentPoll.getPollId()
                + "_" + System.currentTimeMillis() + ".pdf";
        File file = new File(dir, fileName);

        FileOutputStream fos = new FileOutputStream(file);
        document.writeTo(fos);
        document.close();
        fos.close();

        return file;
    }

    private Paint makePaint(int color, float textSizePt, boolean bold, Paint.Align align) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(textSizePt);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextAlign(align);
        return p;
    }


    private float drawPdfRow(Canvas canvas, String label, String value, float y,
                             int labelX, int valueX, Paint labelPaint, Paint valuePaint) {
        canvas.drawText(label + ":", labelX, y, labelPaint);
        canvas.drawText(value, valueX, y, valuePaint);
        return y + 20f;
    }


    private File generateCsvFile() throws IOException {
        List<String> options = currentPoll.getOptions();

        StringBuilder sb = new StringBuilder();
        sb.append("VibeCheck Poll Report\n");
        sb.append("Generated,").append(getFormattedDate()).append("\n\n");
        sb.append("Poll Title,").append(escapeCsv(currentPoll.getTitle())).append("\n");
        sb.append("Poll Code,").append(currentPoll.getPollId()).append("\n");
        sb.append("Status,").append(currentPoll.getStatus()).append("\n");
        sb.append("Total Votes,").append(totalVotes).append("\n\n");
        sb.append("Option,Votes,Percentage\n");

        for (int i = 0; i < options.size(); i++) {
            float pct = totalVotes > 0 ? (voteCounts[i] * 100f / totalVotes) : 0f;
            sb.append(escapeCsv(options.get(i)))
                    .append(",").append(voteCounts[i])
                    .append(",").append(String.format("%.1f%%", pct))
                    .append("\n");
        }

        File dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (dir == null) throw new IOException("External storage unavailable.");
        if (!dir.exists()) dir.mkdirs();

        String fileName = "VibeCheck_" + currentPoll.getPollId()
                + "_" + System.currentTimeMillis() + ".csv";
        File file = new File(dir, fileName);

        FileOutputStream fos = new FileOutputStream(file);
        fos.write(sb.toString().getBytes("UTF-8"));
        fos.close();

        return file;
    }


    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }


    private void shareFile(File file, String mimeType) {
        Uri contentUri = FileProvider.getUriForFile(
                this,
                getApplicationContext().getPackageName() + ".fileprovider",
                file);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(mimeType);
        shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT,
                getString(R.string.share_subject_prefix) + currentPoll.getTitle());
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(shareIntent,
                getString(R.string.share_report_title)));
    }

    private String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM dd, yyyy  HH:mm", Locale.getDefault());
        return sdf.format(new Date());
    }


    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() > maxLength ? text.substring(0, maxLength - 3) + "..." : text;
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}