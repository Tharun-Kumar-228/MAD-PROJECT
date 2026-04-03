package com.example.expensesplitter;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.util.Locale;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import androidx.core.content.FileProvider;

import java.util.ArrayList;
import java.util.List;

public class ExpenseTracingActivity extends AppCompatActivity {

    private RecyclerView recyclerTrace;
    private ExpenseAdapter adapter;
    private ExpenseDbHelper dbHelper;
    private String friendName;
    private Button btnSettle;
    private String savedReceiptUri = "";
    private TextView activeProofStatusView = null; // Pointer for the dialog view updater
    
    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && activeProofStatusView != null) {
                    String localPath = copyUriToInternalStorage(uri);
                    if (localPath != null) {
                        savedReceiptUri = localPath;
                        activeProofStatusView.setText("Proof Attached");
                        activeProofStatusView.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_tracing);

        friendName = getIntent().getStringExtra("FRIEND_NAME");
        if (friendName == null) friendName = "";

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("History with " + friendName);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        dbHelper = new ExpenseDbHelper(this);
        recyclerTrace = findViewById(R.id.recyclerTrace);
        recyclerTrace.setLayoutManager(new LinearLayoutManager(this));
        
        btnSettle = findViewById(R.id.btnSettle);
        btnSettle.setOnClickListener(v -> confirmSettleUp());

        loadHistory();
    }
    
    private void loadHistory() {
        List<Expense> all = dbHelper.getAllExpenses();
        List<Expense> filtered = new ArrayList<>();
        double netOwedToMe = 0.0;
        
        for (Expense exp : all) {
            boolean matches = false;
            String payer = exp.getPayer().trim();
            if (payer.equalsIgnoreCase(friendName) && exp.getParticipants().toLowerCase().contains("me")) {
                matches = true;
                // I owe them my split
                double mySplit = getSplitAmount(exp, "me");
                netOwedToMe -= mySplit;
            } else if (payer.equalsIgnoreCase("Me") && exp.getParticipants().toLowerCase().contains(friendName.toLowerCase())) {
                matches = true;
                // They owe me their split
                double theirSplit = getSplitAmount(exp, friendName);
                netOwedToMe += theirSplit;
            }
            
            if (matches) {
                filtered.add(exp);
            }
        }
        
        adapter = new ExpenseAdapter(filtered, exp -> {}); // Empty listener, no deleting from history
        recyclerTrace.setAdapter(adapter);
        
        if (Math.abs(netOwedToMe) < 0.01) {
            btnSettle.setText("All Settled Up! 🎉");
            btnSettle.setEnabled(false);
            btnSettle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF45A29E));
        } else if (netOwedToMe > 0) {
            btnSettle.setText("Settle Up (They owe ₹" + String.format("%.2f", netOwedToMe) + ")");
            btnSettle.setEnabled(true);
        } else {
            btnSettle.setText("Settle Up (You owe ₹" + String.format("%.2f", Math.abs(netOwedToMe)) + ")");
            btnSettle.setEnabled(true);
        }
    }
    
    private double getSplitAmount(Expense exp, String target) {
        String[] parts = exp.getParticipants().split(",");
        for (String p : parts) {
            if (p.trim().isEmpty()) continue;
            String[] splitTarget = p.split(":");
            if (splitTarget[0].trim().equalsIgnoreCase(target)) {
                if (splitTarget.length > 1) {
                    try { return Double.parseDouble(splitTarget[1].trim()); } catch (Exception e) {}
                }
            }
        }
        return exp.getAmount() / parts.length;
    }
    
    private double calculateNetDebt() {
        List<Expense> all = dbHelper.getAllExpenses();
        double netOwedToMe = 0.0;
        for (Expense exp : all) {
            String payer = exp.getPayer().trim();
            if (payer.equalsIgnoreCase(friendName) && exp.getParticipants().toLowerCase().contains("me")) {
                netOwedToMe -= getSplitAmount(exp, "me");
            } else if (payer.equalsIgnoreCase("Me") && exp.getParticipants().toLowerCase().contains(friendName.toLowerCase())) {
                netOwedToMe += getSplitAmount(exp, friendName);
            }
        }
        return netOwedToMe;
    }

    private void confirmSettleUp() {
        savedReceiptUri = ""; // clear old logic
        activeProofStatusView = null;
        double netOwedToMe = calculateNetDebt();
        if (Math.abs(netOwedToMe) < 0.01) return;

        LayoutInflater inflater = getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_settle, null);
        TextInputEditText etSettleAmount = view.findViewById(R.id.etSettleAmount);
        Button btnAttachProof = view.findViewById(R.id.btnAttachProof);
        TextView tvProofStatus = view.findViewById(R.id.tvProofStatus);

        etSettleAmount.setText(String.format(Locale.US, "%.2f", Math.abs(netOwedToMe)));

        btnAttachProof.setOnClickListener(v -> {
            activeProofStatusView = tvProofStatus;
            mGetContent.launch("image/*");
        });

        new AlertDialog.Builder(this)
            .setTitle("Settle Up with " + friendName)
            .setView(view)
            .setPositiveButton("Settle", (d, w) -> {
                String amtStr = etSettleAmount.getText().toString();
                if (!amtStr.isEmpty()) {
                    try {
                        double customAmt = Double.parseDouble(amtStr);
                        insertCustomSettlement(customAmt, netOwedToMe);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                    }
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void insertCustomSettlement(double amt, double netOwedToMe) {
        String payer;
        String parts;
        
        if (netOwedToMe > 0) {
            // They owe me. To neutralize, they pay me.
            payer = friendName;
            parts = "Me:" + String.format(Locale.US, "%.2f", amt);
        } else {
            // I owe them. To neutralize, I pay them.
            payer = "Me";
            parts = friendName + ":" + String.format(Locale.US, "%.2f", amt);
        }
        
        Expense settlement = new Expense(0, "Settlement", amt, payer, parts, System.currentTimeMillis(), "General", "Debt Resolution", savedReceiptUri, "");
        dbHelper.insertExpense(settlement);
        Toast.makeText(this, "Recorded partial/full settlement!", Toast.LENGTH_SHORT).show();
        loadHistory();
    }
    
    private String copyUriToInternalStorage(Uri uri) {
        try {
            File receiptsDir = new File(getFilesDir(), "receipts");
            if (!receiptsDir.exists()) receiptsDir.mkdir();

            String fileName = "proof_" + System.currentTimeMillis() + ".jpg";
            File destinationFile = new File(receiptsDir, fileName);

            InputStream is = getContentResolver().openInputStream(uri);
            OutputStream os = new FileOutputStream(destinationFile);
            byte[] buffer = new byte[4096];
            int length;
            while ((length = is.read(buffer)) > 0) {
                os.write(buffer, 0, length);
            }
            os.flush();
            os.close();
            is.close();
            return destinationFile.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to copy proof", Toast.LENGTH_SHORT).show();
            return null;
        }
    }
}
