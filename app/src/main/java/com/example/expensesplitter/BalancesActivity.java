package com.example.expensesplitter;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import android.widget.TextView;
import androidx.appcompat.widget.SearchView;

public class BalancesActivity extends AppCompatActivity {

    private RecyclerView recyclerViewBalances;
    private BalanceAdapter adapter;
    private List<PersonBalance> allBalances;
    private ExpenseDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_balances);

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        dbHelper = new ExpenseDbHelper(this);
        recyclerViewBalances = findViewById(R.id.recyclerViewBalances);
        recyclerViewBalances.setLayoutManager(new LinearLayoutManager(this));

        allBalances = calculateBalances();
        if (allBalances.isEmpty()) {
            PersonBalance p = new PersonBalance("Everyone");
            allBalances.add(p);
        }

        adapter = new BalanceAdapter(new ArrayList<>(allBalances));
        recyclerViewBalances.setAdapter(adapter);
        
        SearchView searchViewBalances = findViewById(R.id.searchViewBalances);
        searchViewBalances.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }
            @Override
            public boolean onQueryTextChange(String newText) {
                filter(newText);
                return true;
            }
        });
    }
    
    private void filter(String text) {
        List<PersonBalance> filteredList = new ArrayList<>();
        for (PersonBalance item : allBalances) {
            if (item.getPersonName().toLowerCase().contains(text.toLowerCase())) {
                filteredList.add(item);
            }
        }
        adapter.filterList(filteredList);
    }
    
    private double totalOwedToYou = 0.0;
    private double totalYouOwe = 0.0;

    private List<PersonBalance> calculateBalances() {
        List<Expense> expenses = dbHelper.getAllExpenses();
        // netBalances keys are Friend Names. The Double is how much THEY owe ME (+ is they owe me, - is I owe them).
        Map<String, Double> meNetBalances = new HashMap<>();

        for (Expense exp : expenses) {
            String rawPayer = exp.getPayer().trim();
            String payer = rawPayer;
            if (rawPayer.length() > 0) {
                payer = rawPayer.substring(0, 1).toUpperCase(Locale.ROOT) + rawPayer.substring(1).toLowerCase(Locale.ROOT);
            }
            
            String[] parts = exp.getParticipants().split(",");
            Map<String, Double> participantSplits = new HashMap<>();
            
            for (String p : parts) {
                if (p.trim().isEmpty()) continue;
                String[] splitTarget = p.split(":");
                String rawName = splitTarget[0].trim();
                String name = rawName;
                if (rawName.length() > 0) {
                    name = rawName.substring(0, 1).toUpperCase(Locale.ROOT) + rawName.substring(1).toLowerCase(Locale.ROOT);
                }
                double splitAmt = 0.0;
                if (splitTarget.length > 1) {
                    try { splitAmt = Double.parseDouble(splitTarget[1].trim()); } 
                    catch (NumberFormatException e) { splitAmt = exp.getAmount() / parts.length; }
                } else {
                    splitAmt = exp.getAmount() / parts.length;
                }
                participantSplits.put(name, splitAmt);
            }
            
            if (payer.equalsIgnoreCase("Me")) {
                // I paid! Everyone else owes me their split.
                for (Map.Entry<String, Double> entry : participantSplits.entrySet()) {
                    String friend = entry.getKey();
                    if (!friend.equalsIgnoreCase("Me")) {
                        meNetBalances.put(friend, meNetBalances.getOrDefault(friend, 0.0) + entry.getValue());
                    }
                }
            } else {
                // Someone else paid! If I am a participant, I owe them my split.
                if (participantSplits.containsKey("Me") || participantSplits.containsKey("me")) {
                    double mySplit = participantSplits.getOrDefault("Me", participantSplits.getOrDefault("me", 0.0));
                    meNetBalances.put(payer, meNetBalances.getOrDefault(payer, 0.0) - mySplit);
                }
            }
        }

        List<PersonBalance> finalBalances = new ArrayList<>();
        totalOwedToYou = 0.0;
        totalYouOwe = 0.0;

        for (Map.Entry<String, Double> entry : meNetBalances.entrySet()) {
            double amount = Math.round(entry.getValue() * 100.0) / 100.0;
            if (Math.abs(amount) < 0.01) continue; // Resolved
            
            PersonBalance pb = new PersonBalance(entry.getKey());
            if (amount > 0) {
                pb.addAmountTheyOweYou(amount);
                totalOwedToYou += amount;
            } else {
                pb.addAmountYouOweThem(Math.abs(amount));
                totalYouOwe += Math.abs(amount);
            }
            finalBalances.add(pb);
        }
        
        TextView tvYouOwe = findViewById(R.id.tvTotalYouOwe);
        TextView tvOwedToYou = findViewById(R.id.tvTotalOwedToYou);
        tvYouOwe.setText(String.format("₹%.2f", totalYouOwe));
        tvOwedToYou.setText(String.format("₹%.2f", totalOwedToYou));

        return finalBalances;
    }
}
