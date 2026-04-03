package com.example.expensesplitter;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.ContactsContract;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import androidx.core.content.FileProvider;

public class AddExpenseActivity extends AppCompatActivity {

    private TextInputEditText etTitle, etAmount, etNotes;
    private AutoCompleteTextView etPayer, etAddParticipant, etCategory, etContext;
    private Button btnAddParticipant, btnSave, btnDatePicker, btnAttachReceipt;
    private TextView tvReceiptStatus;
    private LinearLayout layoutParticipantsList;
    private TextView tvRemaining;
    private ExpenseDbHelper dbHelper;
    private MaterialToolbar toolbar;
    private ChipGroup chipGroupPayer;
    private MaterialButtonToggleGroup toggleSplitType;

    private List<SplitRow> splitRows = new ArrayList<>();
    private double totalAmount = 0.0;
    private String selectedPayer = "";
    private long selectedDate = System.currentTimeMillis();
    private String savedReceiptUri = "";
    private int currentSplitMode = 0; // 0=Exact, 1=Equal, 2=Shares
    
    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    String localPath = copyUriToInternalStorage(uri);
                    if (localPath != null) {
                        savedReceiptUri = localPath;
                        tvReceiptStatus.setText("Receipt attached (Tap to view)");
                        tvReceiptStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
                    }
                }
            });

    class SplitRow {
        View view;
        String name;
        double amount;
        TextInputEditText etSplitAmount;

        SplitRow(View view, String name) {
            this.view = view;
            this.name = name;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        dbHelper = new ExpenseDbHelper(this);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        etPayer = findViewById(R.id.etPayer);
        etCategory = findViewById(R.id.etCategory);
        etContext = findViewById(R.id.etContext);
        etNotes = findViewById(R.id.etNotes);
        etAddParticipant = findViewById(R.id.etAddParticipant);
        btnAddParticipant = findViewById(R.id.btnAddParticipant);
        btnAttachReceipt = findViewById(R.id.btnAttachReceipt);
        tvReceiptStatus = findViewById(R.id.tvReceiptStatus);
        btnSave = findViewById(R.id.btnSave);
        layoutParticipantsList = findViewById(R.id.layoutParticipantsList);
        tvRemaining = findViewById(R.id.tvRemaining);
        chipGroupPayer = findViewById(R.id.chipGroupPayer);
        toggleSplitType = findViewById(R.id.toggleSplitType);
        
        btnDatePicker = findViewById(R.id.btnDatePicker);
        btnDatePicker.setOnClickListener(v -> showDatePicker());
        
        btnAttachReceipt.setOnClickListener(v -> mGetContent.launch("image/*"));
        
        tvReceiptStatus.setOnClickListener(v -> {
            if (savedReceiptUri != null && !savedReceiptUri.isEmpty()) {
                openReceiptPreview(savedReceiptUri);
            }
        });
        
        toggleSplitType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnSplitEqual) currentSplitMode = 1;
                else if (checkedId == R.id.btnSplitExact) currentSplitMode = 0;
                else if (checkedId == R.id.btnSplitShares) currentSplitMode = 2;
                recalculateSplits();
            }
        });

        // "Add phone contact" logic
        ImageButton btnAddPhoneContact = findViewById(R.id.btnAddPhoneContact);
        btnAddPhoneContact.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_INSERT);
            intent.setType(ContactsContract.Contacts.CONTENT_TYPE);
            String typedName = etAddParticipant.getText().toString().trim();
            if(!typedName.isEmpty()) {
                intent.putExtra(ContactsContract.Intents.Insert.NAME, typedName);
            }
            startActivity(intent);
        });

        // Fetch unique names for autocomplete
        loadAutoCompleteData();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, 100);
        }

        etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                try {
                    totalAmount = Double.parseDouble(s.toString());
                } catch (NumberFormatException e) {
                    totalAmount = 0.0;
                }
                updateRemaining();
                updateSlidersMax();
            }
        });

        btnAddParticipant.setOnClickListener(v -> {
            String name = etAddParticipant.getText().toString().trim();
            if (name.isEmpty()) return;
            addParticipantRow(name);
            etAddParticipant.setText("");
        });
        
        setupQuickAddChips();
        setupCategories();

        btnSave.setOnClickListener(v -> saveExpense());
    }
    
    private String copyUriToInternalStorage(Uri uri) {
        try {
            File receiptsDir = new File(getFilesDir(), "receipts");
            if (!receiptsDir.exists()) receiptsDir.mkdir();

            String fileName = "receipt_" + System.currentTimeMillis() + ".jpg";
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
            Toast.makeText(this, "Failed to copy receipt", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private void openReceiptPreview(String path) {
        try {
            File file = new File(path);
            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(contentUri, "image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Cannot open preview", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void setupCategories() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        Set<String> savedCat = prefs.getStringSet("CUSTOM_CATEGORIES", new HashSet<>());
        List<String> categories = new ArrayList<>(Arrays.asList("General", "Food 🍔", "Travel 🚗", "Entertainment 🍿", "Groceries 🛒"));
        if(savedCat != null) categories.addAll(savedCat);
        
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        etCategory.setAdapter(catAdapter);
    }
    
    private void setupQuickAddChips() {
        ChipGroup quickGroup = findViewById(R.id.chipGroupQuickAdd);
        String[][] presets = {
            {"Rent", "Monthly Bills"},
            {"Internet", "Monthly Bills"},
            {"Groceries", "Grocery Run"},
            {"Uber", "Travel 🚗"}
        };
        for(String[] preset : presets) {
            Chip c = new Chip(this);
            c.setText(preset[0]);
            c.setOnClickListener(v -> {
                etTitle.setText(preset[0]);
                etContext.setText(preset[1]);
                if (preset[0].equals("Uber") || preset[0].equals("Groceries")) etCategory.setText(preset[1]);
            });
            quickGroup.addView(c);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadAutoCompleteData(); // Reload with contacts
        }
    }

    private void loadAutoCompleteData() {
        Set<String> uniqueNames = new HashSet<>(dbHelper.getUniqueNames());
        
        // Add contacts if permission granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            Cursor cursor = getContentResolver().query(
                ContactsContract.Contacts.CONTENT_URI,
                new String[]{ContactsContract.Contacts.DISPLAY_NAME},
                null, null, null);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String name = cursor.getString(0);
                    if (name != null && !name.trim().isEmpty()) {
                        uniqueNames.add(name.trim());
                    }
                }
                cursor.close();
            }
        }

        List<String> combinedNames = new ArrayList<>(uniqueNames);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, combinedNames);
        etPayer.setAdapter(adapter);
        etAddParticipant.setAdapter(adapter);
        
        String[] categories = new String[]{"General", "Food 🍔", "Travel 🚗", "Entertainment 🍿", "Groceries 🛒"};
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        etCategory.setAdapter(catAdapter);

        chipGroupPayer.removeAllViews();
        // Always add "Me"
        if (!combinedNames.contains("Me")) combinedNames.add(0, "Me");
        else { combinedNames.remove("Me"); combinedNames.add(0, "Me"); }
        
        for (String name : combinedNames) {
            Chip chip = new Chip(this);
            chip.setText(name);
            chip.setCheckable(true);
            chip.setClickable(true);
            chipGroupPayer.addView(chip);
        }
        
        chipGroupPayer.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip selectedChip = findViewById(checkedIds.get(0));
                etPayer.setText(selectedChip.getText().toString());
            }
        });
    }
    
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(selectedDate);
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        android.app.DatePickerDialog datePickerDialog = new android.app.DatePickerDialog(
                this,
                (view, year1, month1, dayOfMonth) -> {
                    Calendar newDate = Calendar.getInstance();
                    newDate.set(year1, month1, dayOfMonth);
                    selectedDate = newDate.getTimeInMillis();
                    btnDatePicker.setText(String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, month1 + 1, year1));
                },
                year, month, day);
        datePickerDialog.show();
    }
    
    private void recalculateSplits() {
        if (splitRows.isEmpty() || totalAmount <= 0) return;
        if (currentSplitMode == 1) { // Equal
            double equalShare = totalAmount / splitRows.size();
            for (SplitRow row : splitRows) {
                row.amount = equalShare;
                row.etSplitAmount.setText(String.format(Locale.getDefault(), "%.2f", row.amount));
                row.etSplitAmount.setEnabled(false); // Lock when equal
            }
        } else if (currentSplitMode == 0) { // Exact
            for (SplitRow row : splitRows) {
                row.etSplitAmount.setEnabled(true);
            }
        } else if (currentSplitMode == 2) { // Shares
            double totalShares = 0;
            for (SplitRow row : splitRows) {
                row.etSplitAmount.setEnabled(true);
                totalShares += row.amount; // Interpreted as shares
            }
            if (totalShares > 0) { // Only calculate if shares are valid
                for (SplitRow row : splitRows) {
                    double finalAmt = (row.amount / totalShares) * totalAmount;
                    // Don't setText otherwise it overwrites the manual share input, we calculate the split logically on save.
                }
            }
        }
        updateRemaining();
    }
    
    private void applyEqualSplit() {
        if (splitRows.isEmpty() || totalAmount <= 0) return;
        double equalShare = totalAmount / splitRows.size();
        for (SplitRow row : splitRows) {
            row.amount = equalShare;
            row.etSplitAmount.setText(String.format(Locale.getDefault(), "%.2f", row.amount));
        }
        updateRemaining();
    }

    private void addParticipantRow(String name) {
        // Prevent duplicate names in list
        for (SplitRow row : splitRows) {
            if (row.name.equalsIgnoreCase(name)) {
                Toast.makeText(this, "Participant already added", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        View rowView = LayoutInflater.from(this).inflate(R.layout.item_split_row, layoutParticipantsList, false);
        TextView tvName = rowView.findViewById(R.id.tvParticipantName);
        TextInputEditText etSplitAmount = rowView.findViewById(R.id.etSplitAmount);
        ImageButton btnIncrease = rowView.findViewById(R.id.btnIncrease);
        ImageButton btnDecrease = rowView.findViewById(R.id.btnDecrease);

        tvName.setText(name);

        final SplitRow row = new SplitRow(rowView, name);
        row.etSplitAmount = etSplitAmount;
        splitRows.add(row);

        // Handling EditText changes carefully
        etSplitAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (etSplitAmount.hasFocus()) {
                    try {
                        row.amount = Double.parseDouble(s.toString());
                    } catch (NumberFormatException e) {
                        row.amount = 0.0;
                    }
                    updateRemaining();
                }
            }
        });

        btnIncrease.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            row.amount += 10.0;
            etSplitAmount.setText(String.format(Locale.getDefault(), "%.1f", row.amount));
            updateRemaining();
        });

        btnDecrease.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            row.amount -= 10.0;
            if (row.amount < 0) row.amount = 0;
            etSplitAmount.setText(String.format(Locale.getDefault(), "%.1f", row.amount));
            updateRemaining();
        });

        layoutParticipantsList.addView(rowView);
    }

    private void updateSlidersMax() {
        // Obsolete (Sliders removed)
    }

    private void updateRemaining() {
        double currentSum = 0;
        for (SplitRow row : splitRows) {
            currentSum += row.amount;
        }
        double remaining = totalAmount - currentSum;
        tvRemaining.setText(String.format(Locale.getDefault(), "Remaining to split: ₹%.2f", remaining));
        if (Math.abs(remaining) > 0.1) {
            tvRemaining.setTextColor(getResources().getColor(android.R.color.holo_red_dark, null));
        } else {
            tvRemaining.setTextColor(getResources().getColor(android.R.color.holo_green_dark, null));
        }
    }

    private void saveExpense() {
        String title = etTitle.getText().toString().trim();
        String payer = etPayer.getText().toString().trim();
        String category = etCategory.getText().toString().trim();
        String context = etContext.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();
        if (category.isEmpty()) category = "General";
        else {
            SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
            Set<String> savedCat = new HashSet<>(prefs.getStringSet("CUSTOM_CATEGORIES", new HashSet<>()));
            savedCat.add(category);
            prefs.edit().putStringSet("CUSTOM_CATEGORIES", savedCat).apply();
            setupCategories(); // Refresh for next time
        }

        if (title.isEmpty() || totalAmount <= 0.01 || payer.isEmpty() || splitRows.isEmpty()) {
            Toast.makeText(this, "Please fill Title, Amount, select Who Paid, and add Participants", Toast.LENGTH_LONG).show();
            return;
        }

        double sum = 0.0;
        double totalShares = 0.0;
        if (currentSplitMode == 2) {
            for (SplitRow row : splitRows) totalShares += row.amount;
        }
        
        StringBuilder participantsRaw = new StringBuilder();
        for (int i = 0; i < splitRows.size(); i++) {
            SplitRow row = splitRows.get(i);
            double finalAmount = row.amount;
            if (currentSplitMode == 2 && totalShares > 0) {
                finalAmount = (row.amount / totalShares) * totalAmount; // Calculate share mapping dynamically
            }
            sum += finalAmount;
            participantsRaw.append(row.name).append(":").append(String.format(Locale.US, "%.2f", finalAmount));
            if (i < splitRows.size() - 1) {
                participantsRaw.append(",");
            }
        }

        if (currentSplitMode != 2 && Math.abs(totalAmount - sum) > 0.1) {
            Toast.makeText(this, "Split amounts must equal Total Amount!", Toast.LENGTH_SHORT).show();
            return;
        }

        Expense expense = new Expense(0, title, totalAmount, payer, participantsRaw.toString(), selectedDate, category, context, savedReceiptUri, notes);
        long id = dbHelper.insertExpense(expense);

        if (id != -1) {
            checkBudgetAndWarn();
            Toast.makeText(this, "Expense Saved", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Error saving expense", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void checkBudgetAndWarn() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        float budgetLimit = prefs.getFloat("MONTHLY_BUDGET", -1f);
        if (budgetLimit <= 0) return; // No budget set
        
        List<Expense> allExp = dbHelper.getAllExpenses();
        double monthlySpent = 0;
        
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
                }
            }
        }
        
        if (monthlySpent > budgetLimit) {
            sendBudgetNotification(monthlySpent, budgetLimit);
        }
    }
    
    private void sendBudgetNotification(double spent, float limit) {
        String channelId = "budget_alerts";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Budget Alerts", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
        
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.app_logo)
                .setContentTitle("⚠️ Budget Exceeded!")
                .setContentText(String.format("You have spent ₹%.2f (Limit: ₹%.2f)", spent, limit))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);
                
        try {
            NotificationManagerCompat.from(this).notify(101, builder.build());
        } catch (SecurityException e) {
            // Permission missing for POST_NOTIFICATIONS on API 33+, safe fallback
        }
    }
}
