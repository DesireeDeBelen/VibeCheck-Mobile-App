package com.debelen.vibecheck.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.debelen.vibecheck.R;
import com.debelen.vibecheck.utils.Utils;
import com.google.android.material.card.MaterialCardView;

import java.util.List;


public class OptionAdapter extends RecyclerView.Adapter<OptionAdapter.OptionViewHolder> {


    public interface OnOptionSelectedListener {
        void onOptionSelected(int position);
    }


    private final List<String> options;
    private final OnOptionSelectedListener listener;
    private int selectedPosition = -1;
    private boolean votingEnabled = true;

    public OptionAdapter(List<String> options, OnOptionSelectedListener listener) {
        this.options = options;
        this.listener = listener;
    }


    static class OptionViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardOption;
        final TextView tvOptionText;
        final ImageView ivCheck;

        OptionViewHolder(View itemView) {
            super(itemView);
            cardOption = itemView.findViewById(R.id.cardOption);
            tvOptionText = itemView.findViewById(R.id.tvOptionText);
            ivCheck = itemView.findViewById(R.id.ivCheck);
        }
    }



    @NonNull
    @Override
    public OptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_option_vote, parent, false);
        return new OptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OptionViewHolder holder, int position) {
        holder.tvOptionText.setText(options.get(position));

        boolean isSelected = (position == selectedPosition);


        holder.ivCheck.setVisibility(isSelected ? View.VISIBLE : View.GONE);


        if (isSelected) {
            holder.cardOption.setStrokeColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
            holder.cardOption.setStrokeWidth(
                    Utils.dpToPx(holder.itemView.getContext(), 2));
        } else {

            holder.cardOption.setStrokeColor(android.graphics.Color.TRANSPARENT);
            holder.cardOption.setStrokeWidth(
                    Utils.dpToPx(holder.itemView.getContext(), 2));
        }


        holder.cardOption.setOnClickListener(v -> {

            if (!votingEnabled) return;

            int previous = selectedPosition;
            selectedPosition = holder.getAdapterPosition();

            // Refresh only the two affected cards for efficiency
            notifyItemChanged(previous);
            notifyItemChanged(selectedPosition);

            listener.onOptionSelected(selectedPosition);
        });
    }

    @Override
    public int getItemCount() {
        return options != null ? options.size() : 0;
    }


    public int getSelectedPosition() {
        return selectedPosition;
    }


    public void setVotingEnabled(boolean enabled) {
        this.votingEnabled = enabled;
        notifyDataSetChanged();
    }
}