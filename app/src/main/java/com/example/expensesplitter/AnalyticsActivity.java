package com.example.expensesplitter;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public class AnalyticsActivity extends AppCompatActivity {

    private TextInputEditText etBudgetLimit;
    private Button btnSaveBudget;
    private TextView tvBudgetStatus;
    private ProgressBar progressBudget;
    private LinearLayout layoutCategoryBreakdown;
    private PieChartView pieChartView;
    
    private ExpenseDbHelper dbHelper;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);
        
        MaterialToolbar toolbar = findViewById(R.id.toolbarAnalytics);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        
        dbHelper = new ExpenseDbHelper(this);
        prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        
        etBudgetLimit = findViewById(R.id.etBudgetLimit);
        btnSaveBudget = findViewById(R.id.btnSaveBudget);
        tvBudgetStatus = findViewById(R.id.tvBudgetStatus);
        progressBudget = findViewById(R.id.progressBudget);
        layoutCategoryBreakdown = findViewById(R.id.layoutCategoryBreakdown);
        pieChartView = findViewById(R.id.pieChartView);
        
        Button btnExportCsv = findViewById(R.id.btnExportCsv);
        btnExportCsv.setOnClickListener(v -> ExportEngine.exportToCSV(this, dbHelper.getAllExpenses()));
        
        float savedBudget = prefs.getFloat("MONTHLY_BUDGET", 0f);
        if (savedBudget > 0) {
            etBudgetLimit.setText(String.valueOf(savedBudget));
        }
        
        btnSaveBudget.setOnClickListener(v -> {
            try {
                float newBudget = Float.parseFloat(etBudgetLimit.getText().toString());
                prefs.edit().putFloat("MONTHLY_BUDGET", newBudget).apply();
                Toast.makeText(this, "Budget Updated!", Toast.LENGTH_SHORT).show();
                loadAnalytics();
            } catch (Exception e) {
                Toast.makeText(this, "Invalid Budget", Toast.LENGTH_SHORT).show();
            }
        });
        
        loadAnalytics();
    }
    
    private void loadAnalytics() {
        List<Expense> allExp = dbHelper.getAllExpenses();
        double monthlySpent = 0;
        Map<String, Double> categoryTotals = new HashMap<>();
        
        for (Expense exp : allExp) {
            String p = exp.getPayer().trim();
            boolean iPaid = p.equalsIgnoreCase("Me");
            
            // Calculate my exact consumption
            String[] parts = exp.getParticipants().split(",");
            for (String pr : parts) {
                if (pr.trim().isEmpty()) continue;
                String[] sT = pr.split(":");
                if (sT[0].trim().equalsIgnoreCase("Me")) {
                    double mySplit = 0;
                    if (sT.length > 1) {
                        try { mySplit = Double.parseDouble(sT[1].trim()); } catch (Exception e) {}
                    } else {
                        mySplit = exp.getAmount() / parts.length;
                    }
                    monthlySpent += mySplit;
                    
                    String cat = exp.getCategory();
                    if (cat == null || cat.isEmpty()) cat = "General";
                    if (cat.equals("Settlement")) continue; // Don't track settlements in category
                    
                    categoryTotals.put(cat, categoryTotals.getOrDefault(cat, 0.0) + mySplit);
                }
            }
        }
        
        float budgetLimit = prefs.getFloat("MONTHLY_BUDGET", -1f);
        if (budgetLimit > 0) {
            tvBudgetStatus.setText(String.format("Spent: ₹%.2f / ₹%.2f", monthlySpent, budgetLimit));
            int progress = (int) ((monthlySpent / budgetLimit) * 100);
            progressBudget.setProgress(Math.min(progress, 100));
            
            if (monthlySpent > budgetLimit) {
                progressBudget.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#FF4C4C"))); // Red
                tvBudgetStatus.setTextColor(Color.parseColor("#FF4C4C"));
            } else {
                progressBudget.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#45A29E"))); // Green
                tvBudgetStatus.setTextColor(Color.parseColor("#45A29E"));
            }
        } else {
            tvBudgetStatus.setText(String.format("Spent: ₹%.2f (No Budget Set)", monthlySpent));
            progressBudget.setProgress(0);
        }
        
        layoutCategoryBreakdown.removeAllViews();
        Map<String, Float> pieData = new HashMap<>();
        Map<String, Integer> pieColors = new HashMap<>();
        int[] palette = {0xFFEF5350, 0xFF42A5F5, 0xFF66BB6A, 0xFFFFCA28, 0xFFAB47BC, 0xFF26A69A, 0xFFEC407A, 0xFFFF7043};
        int cIndex = 0;

        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            String cat = entry.getKey();
            Double amt = entry.getValue();
            if (amt <= 0) continue;
            
            pieData.put(cat, amt.floatValue());
            int assignedColor = palette[cIndex % palette.length];
            pieColors.put(cat, assignedColor);
            cIndex++;

            TextView tv = new TextView(this);
            tv.setText(cat + " - ₹" + String.format(Locale.getDefault(), "%.2f", amt));
            tv.setTextSize(16f);
            tv.setTextColor(assignedColor);
            tv.setPadding(0, 16, 0, 16);
            layoutCategoryBreakdown.addView(tv);
            
            View divider = new View(this);
            divider.setBackgroundColor(Color.LTGRAY);
            divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2));
            layoutCategoryBreakdown.addView(divider);
        }
        
        if (pieChartView != null) {
            pieChartView.setData(pieData, pieColors);
        }
    }
}
