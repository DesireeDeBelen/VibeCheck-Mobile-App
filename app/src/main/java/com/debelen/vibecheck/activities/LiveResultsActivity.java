package com.debelen.vibecheck.activities;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.firebase.FirebaseHelper;
import com.debelen.vibecheck.models.Poll;
import com.debelen.vibecheck.utils.Utils;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;


public class LiveResultsActivity extends AppCompatActivity {


    public static final String EXTRA_POLL = "poll";

    // UI references
    private ImageView btnBack;
    private TextView tvPollTitle;
    private TextView tvLiveBadge;
    private TextView tvTotalVotes;
    private HorizontalBarChart barChart;
    private LinearLayout resultsContainer;


    private Poll currentPoll;


    private ValueEventListener voteCountsListener;


    private ObjectAnimator livePulseAnimator;


    private boolean isFirstLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_live_results);

        currentPoll = (Poll) getIntent().getSerializableExtra(EXTRA_POLL);
        if (currentPoll == null) {
            finish();
            return;
        }

        // Bind views
        btnBack = findViewById(R.id.btnBack);
        tvPollTitle = findViewById(R.id.tvPollTitle);
        tvLiveBadge = findViewById(R.id.tvLiveBadge);
        tvTotalVotes = findViewById(R.id.tvTotalVotes);
        barChart = findViewById(R.id.barChart);
        resultsContainer = findViewById(R.id.resultsContainer);

        tvPollTitle.setText(currentPoll.getTitle());
        resizeChart();
        setupChart();

        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();

        attachVoteCountsListener();

        startLiveAnimation();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Detach the listener to stop receiving updates and save resources
        detachVoteCountsListener();
        // Stop the animation
        stopLiveAnimation();
    }


    private void resizeChart() {
        int optionCount = currentPoll.getOptions() != null ? currentPoll.getOptions().size() : 2;
        int heightDp = 64 * optionCount + 40; // 64dp per bar row + 40dp padding
        ViewGroup.LayoutParams params = barChart.getLayoutParams();
        params.height = Utils.dpToPx(this, heightDp);
        barChart.setLayoutParams(params);
    }


    private void setupChart() {
        int primaryColor = ContextCompat.getColor(this, R.color.primary);


        barChart.setDrawGridBackground(false);
        barChart.setDrawBorders(false);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.setTouchEnabled(false);
        barChart.setDoubleTapToZoomEnabled(false);
        barChart.setPinchZoom(false);
        barChart.setExtraLeftOffset(4f);
        barChart.setExtraRightOffset(16f);
        barChart.setExtraTopOffset(8f);
        barChart.setExtraBottomOffset(8f);


        XAxis xAxis = barChart.getXAxis();
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(false);
        xAxis.setTextColor(primaryColor);
        xAxis.setTextSize(13f);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);

        barChart.getAxisLeft().setEnabled(false);


        barChart.getAxisRight().setEnabled(false);
    }

    private void attachVoteCountsListener() {
        if (currentPoll.getPollId() == null) return;

        voteCountsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                processVoteCounts(snapshot);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        };

        FirebaseHelper.getPollRef(currentPoll.getPollId())
                .child("voteCounts")
                .addValueEventListener(voteCountsListener);
    }


    private void detachVoteCountsListener() {
        if (voteCountsListener != null && currentPoll.getPollId() != null) {
            FirebaseHelper.getPollRef(currentPoll.getPollId())
                    .child("voteCounts")
                    .removeEventListener(voteCountsListener);
        }
    }


    private void processVoteCounts(DataSnapshot snapshot) {
        List<String> options = currentPoll.getOptions();
        if (options == null || options.isEmpty()) return;

        int numOptions = options.size();
        int[] counts = new int[numOptions];


        if (snapshot.exists()) {
            for (DataSnapshot child : snapshot.getChildren()) {
                try {
                    int index = Integer.parseInt(child.getKey());
                    Long value = child.getValue(Long.class);
                    if (index >= 0 && index < numOptions && value != null) {
                        counts[index] = value.intValue();
                    }
                } catch (NumberFormatException e) {

                }
            }
        }

        // Sum up all votes for the total
        int totalVotes = 0;
        for (int count : counts) totalVotes += count;

        // Refresh the UI with the new data
        updateChart(options, counts, totalVotes);
        updateBreakdownList(options, counts, totalVotes);
        tvTotalVotes.setText(String.valueOf(totalVotes));
    }


    private void updateChart(List<String> options, int[] counts, int totalVotes) {
        int primaryColor = ContextCompat.getColor(this, R.color.primary);
        int numOptions = options.size();


        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < numOptions; i++) {
            float percentage = totalVotes > 0 ? (counts[i] * 100f / totalVotes) : 0f;
            entries.add(new BarEntry(i, percentage));
        }

        // Build the data set
        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setColor(primaryColor);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);


        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value > 0.5f ? String.format("%.0f%%", value) : "";
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.65f);

        // Update the X axis labels with the option texts
        String[] labels = options.toArray(new String[0]);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getXAxis().setLabelCount(numOptions);


        barChart.setData(barData);

        if (isFirstLoad) {

            barChart.animateX(600);
            isFirstLoad = false;
        } else {

            barChart.notifyDataSetChanged();
            barChart.invalidate();
        }
    }


    private void updateBreakdownList(List<String> options, int[] counts, int totalVotes) {
        resultsContainer.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(this);

        for (int i = 0; i < options.size(); i++) {
            View row = inflater.inflate(R.layout.item_result_option, resultsContainer, false);

            TextView tvLabel = row.findViewById(R.id.tvOptionLabel);
            TextView tvCount = row.findViewById(R.id.tvVoteCount);
            TextView tvPct = row.findViewById(R.id.tvPercentage);

            float pct = totalVotes > 0 ? (counts[i] * 100f / totalVotes) : 0f;
            String voteWord = counts[i] == 1 ? "vote" : "votes";

            tvLabel.setText(options.get(i));
            tvCount.setText(counts[i] + " " + voteWord);
            tvPct.setText(String.format("%.0f%%", pct));

            resultsContainer.addView(row);
        }
    }


    private void startLiveAnimation() {
        livePulseAnimator = ObjectAnimator.ofFloat(tvLiveBadge, "alpha", 1.0f, 0.4f);
        livePulseAnimator.setDuration(800);
        livePulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        livePulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        livePulseAnimator.start();
    }

    private void stopLiveAnimation() {
        if (livePulseAnimator != null) {
            livePulseAnimator.cancel();
        }
    }
}