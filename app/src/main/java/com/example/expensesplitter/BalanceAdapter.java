package com.example.expensesplitter;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BalanceAdapter extends RecyclerView.Adapter<BalanceAdapter.BalanceViewHolder> {

    private List<PersonBalance> balanceList;

    public BalanceAdapter(List<PersonBalance> balanceList) {
        this.balanceList = balanceList;
    }
    
    public void filterList(List<PersonBalance> filteredList) {
        this.balanceList = filteredList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BalanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_balance, parent, false);
        return new BalanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BalanceViewHolder holder, int position) {
        PersonBalance pb = balanceList.get(position);
        holder.tvPersonName.setText(pb.getPersonName());
        
        holder.layoutSubDebts.removeAllViews();
        
        // Add green elements (Owed to them)
        for(String text : pb.getAmountsOwedToThem()) {
            TextView tv = new TextView(holder.itemView.getContext());
            tv.setText(text);
            tv.setTextColor(Color.parseColor("#45A29E")); // Darker cyan / green variant
            tv.setTextSize(16f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setPadding(0,8,0,8);
            holder.layoutSubDebts.addView(tv);
        }
        
        // Add red elements (Owed by them)
        for(String text : pb.getDebtsOwed()) {
            TextView tv = new TextView(holder.itemView.getContext());
            tv.setText(text);
            tv.setTextColor(Color.parseColor("#FF4C4C")); // Neon red
            tv.setTextSize(16f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setPadding(0,8,0,8);
            holder.layoutSubDebts.addView(tv);
        }
        
        if (pb.getAmountsOwedToThem().isEmpty() && pb.getDebtsOwed().isEmpty()) {
            TextView tv = new TextView(holder.itemView.getContext());
            tv.setText("All settled up! 🎉");
            tv.setTextColor(Color.parseColor("#A0A0A0"));
            tv.setTextSize(16f);
            tv.setTypeface(null, Typeface.ITALIC);
            holder.layoutSubDebts.addView(tv);
        }

        holder.btnShare.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_SUBJECT, "Expense Splitter Breakdown");
            intent.putExtra(Intent.EXTRA_TEXT, pb.generateShareText());
            holder.itemView.getContext().startActivity(Intent.createChooser(intent, "Share Balance via"));
        });
        
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(holder.itemView.getContext(), ExpenseTracingActivity.class);
            intent.putExtra("FRIEND_NAME", pb.getPersonName());
            holder.itemView.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return balanceList.size();
    }

    static class BalanceViewHolder extends RecyclerView.ViewHolder {
        TextView tvPersonName;
        LinearLayout layoutSubDebts;
        Button btnShare;

        public BalanceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPersonName = itemView.findViewById(R.id.tvPersonName);
            layoutSubDebts = itemView.findViewById(R.id.layoutSubDebts);
            btnShare = itemView.findViewById(R.id.btnShare);
        }
    }
}
