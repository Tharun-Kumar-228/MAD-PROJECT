package com.example.expensesplitter;

import android.content.Context;
import android.os.Environment;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExportEngine {
    
    public static void exportToCSV(Context context, List<Expense> expenses) {
        String filename = "ExpenseSplitter_Export_" + System.currentTimeMillis() + ".csv";
        // Use App-Specific external storage to guarantee 100% crash-free execution without dangerous runtime permissions!
        File exportDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (exportDir == null) {
            Toast.makeText(context, "Storage Unavailable!", Toast.LENGTH_SHORT).show();
            return;
        }

        File file = new File(exportDir, filename);

        try (FileWriter writer = new FileWriter(file)) {
            // Write Header
            writer.append("ID,Date,Title,Payer,Amount,Participants,Category,Context,Notes,ReceiptURI\n");

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

            for (Expense exp : expenses) {
                writer.append(String.valueOf(exp.getId())).append(",");
                writer.append(escape(sdf.format(new Date(exp.getDate())))).append(",");
                writer.append(escape(exp.getTitle())).append(",");
                writer.append(escape(exp.getPayer())).append(",");
                writer.append(String.format(Locale.US, "%.2f", exp.getAmount())).append(",");
                writer.append(escape(exp.getParticipants())).append(",");
                writer.append(escape(exp.getCategory())).append(",");
                writer.append(escape(exp.getContext())).append(",");
                writer.append(escape(exp.getNotes())).append(",");
                writer.append(escape(exp.getReceiptUri())).append("\n");
            }
            writer.flush();
            Toast.makeText(context, "Exported successfully to App Downloads: " + filename, Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(context, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String escape(String data) {
        if (data == null) return "";
        String escapedData = data.replaceAll("\\R", " ");
        if (data.contains(",") || data.contains("\"") || data.contains("'")) {
            data = data.replace("\"", "\"\"");
            escapedData = "\"" + data + "\"";
        }
        return escapedData;
    }
}
