package com.debelen.vibecheck.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.models.Poll;
import com.debelen.vibecheck.utils.Constants;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class PollManageAdapter extends RecyclerView.Adapter<PollManageAdapter.PollViewHolder> {


    public interface OnPollActionListener {
        void onOpenPoll(Poll poll);
        void onClosePoll(Poll poll);
        void onResetPoll(Poll poll);
        void onGenerateReport(Poll poll);
    }

    private final List<Poll> polls;
    private final OnPollActionListener listener;

    public PollManageAdapter(List<Poll> polls, OnPollActionListener listener) {
        this.polls = polls;
        this.listener = listener;
    }


    static class PollViewHolder extends RecyclerView.ViewHolder {
        final TextView tvPollTitle;
        final TextView tvStatus;
        final TextView tvPollCode;
        final MaterialButton btnOpen;
        final MaterialButton btnClose;
        final MaterialButton btnReset;
        final MaterialButton btnReport;

        PollViewHolder(View itemView) {
            super(itemView);
            tvPollTitle = itemView.findViewById(R.id.tvPollTitle);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvPollCode = itemView.findViewById(R.id.tvPollCode);
            btnOpen = itemView.findViewById(R.id.btnOpen);
            btnClose = itemView.findViewById(R.id.btnClose);
            btnReset = itemView.findViewById(R.id.btnReset);
            btnReport = itemView.findViewById(R.id.btnReport);
        }
    }

    @NonNull
    @Override
    public PollViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_poll_manage, parent, false);
        return new PollViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PollViewHolder holder, int position) {
        Poll poll = polls.get(position);

        // Title
        String title = (poll.getTitle() != null && !poll.getTitle().isEmpty())
                ? poll.getTitle() : "Untitled Poll";
        holder.tvPollTitle.setText(title);

        // Code
        String code = poll.getPollId() != null ? poll.getPollId() : "------";
        holder.tvPollCode.setText(
                holder.itemView.getContext().getString(R.string.poll_code_prefix) + code);

        // Status badge
        boolean isOpen = Constants.STATUS_OPEN.equals(poll.getStatus());
        holder.tvStatus.setBackgroundResource(
                isOpen ? R.drawable.bg_badge : R.drawable.bg_status_closed);
        holder.tvStatus.setText(
                isOpen ? R.string.poll_status_open : R.string.poll_status_closed);

        // Button states
        holder.btnOpen.setEnabled(!isOpen);
        holder.btnClose.setEnabled(isOpen);

        // Click listeners
        holder.btnOpen.setOnClickListener(v -> listener.onOpenPoll(poll));
        holder.btnClose.setOnClickListener(v -> listener.onClosePoll(poll));
        holder.btnReset.setOnClickListener(v -> listener.onResetPoll(poll));
        holder.btnReport.setOnClickListener(v -> listener.onGenerateReport(poll));
    }

    @Override
    public int getItemCount() {
        return polls != null ? polls.size() : 0;
    }
}