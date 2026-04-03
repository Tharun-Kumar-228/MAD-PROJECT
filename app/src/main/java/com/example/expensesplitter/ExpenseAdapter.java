package com.example.expensesplitter;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import androidx.core.content.FileProvider;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    private List<Expense> expenseList;
    private OnExpenseLongClickListener longClickListener;

    public interface OnExpenseLongClickListener {
        void onExpenseLongClick(Expense expense);
    }

    public ExpenseAdapter(List<Expense> expenseList, OnExpenseLongClickListener longClickListener) {
        this.expenseList = expenseList;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenseList.get(position);
        
        String title = expense.getTitle();
        String lowerTitle = title != null ? title.toLowerCase() : "";
        String emoji = "💳"; // default
        if (lowerTitle.contains("food") || lowerTitle.contains("dinner") || lowerTitle.contains("lunch") || lowerTitle.contains("pizza")) emoji = "🍔";
        else if (lowerTitle.contains("movie") || lowerTitle.contains("cinema") || lowerTitle.contains("film")) emoji = "🍿";
        else if (lowerTitle.contains("trip") || lowerTitle.contains("uber") || lowerTitle.contains("cab") || lowerTitle.contains("taxi")) emoji = "🚖";
        else if (lowerTitle.contains("grocery") || lowerTitle.contains("mart") || lowerTitle.contains("shop")) emoji = "🛒";
        else if (lowerTitle.contains("rent") || lowerTitle.contains("home")) emoji = "🏠";
        else if (lowerTitle.contains("settle")) emoji = "✅";
        
        holder.tvTitle.setText(title);
        
        holder.tvAmount.setText(String.format(Locale.getDefault(), "₹%.2f", expense.getAmount()));
        holder.tvPayer.setText(expense.getPayer());
        
        // Format participants logically
        String parts = expense.getParticipants();
        String[] partsArr = parts.split(",");
        StringBuilder names = new StringBuilder();
        for(int i=0; i<partsArr.length; i++) {
            String[] kv = partsArr[i].split(":");
            if(kv.length > 0) names.append(kv[0]);
            if(i < partsArr.length - 1) names.append(", ");
        }
        holder.tvParticipants.setText(names.toString());
        
        if (expense.getContext() != null && !expense.getContext().isEmpty()) {
            holder.tvContextLabel.setVisibility(View.VISIBLE);
            holder.tvContextLabel.setText(expense.getContext());
        } else {
            holder.tvContextLabel.setVisibility(View.GONE);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        holder.tvDate.setText(sdf.format(new Date(expense.getDate())));
        
        if (expense.getReceiptUri() != null && !expense.getReceiptUri().isEmpty()) {
            holder.ivReceiptBadge.setVisibility(View.VISIBLE);
            holder.itemView.setOnClickListener(v -> {
                try {
                    File file = new File(expense.getReceiptUri());
                    Uri contentUri = FileProvider.getUriForFile(holder.itemView.getContext(), 
                            holder.itemView.getContext().getPackageName() + ".fileprovider", file);
                    
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(contentUri, "image/*");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    holder.itemView.getContext().startActivity(intent);
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(holder.itemView.getContext(), "Cannot open receipt!", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            holder.ivReceiptBadge.setVisibility(View.GONE);
            holder.itemView.setOnClickListener(null); // Clear unused click
        }

        com.google.android.material.card.MaterialCardView card = (com.google.android.material.card.MaterialCardView) holder.itemView;
        if ("Settlement".equalsIgnoreCase(title)) {
            card.setStrokeColor(android.graphics.Color.parseColor("#4CAF50")); // Green
        } else {
            card.setStrokeColor(android.graphics.Color.parseColor("#F44336")); // Red
        }

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onExpenseLongClick(expense);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return expenseList.size();
    }

    public void updateExpenses(List<Expense> newExpenses) {
        this.expenseList = newExpenses;
        notifyDataSetChanged();
    }

    public Expense getExpenseAt(int position) {
        return expenseList.get(position);
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvAmount, tvPayer, tvDate, tvParticipants, tvContextLabel;
        ImageView ivReceiptBadge;

        public ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvPayer = itemView.findViewById(R.id.tvPayer);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvParticipants = itemView.findViewById(R.id.tvParticipants);
            tvContextLabel = itemView.findViewById(R.id.tvContextLabel);
            ivReceiptBadge = itemView.findViewById(R.id.ivReceiptBadge);
        }
    }
}
