package com.example.expensesplitter;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class ExpenseDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "expenses.db";
    private static final int DATABASE_VERSION = 3; // Upgraded to V3 for context, receipt, notes

    public static final String TABLE_EXPENSES = "expenses";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_AMOUNT = "amount";
    public static final String COLUMN_PAYER = "payer";
    public static final String COLUMN_PARTICIPANTS = "participants";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_CATEGORY = "category";
    public static final String COLUMN_CONTEXT = "expense_context";
    public static final String COLUMN_RECEIPT_URI = "receipt_uri";
    public static final String COLUMN_NOTES = "notes";

    private static final String TABLE_CREATE =
            "CREATE TABLE " + TABLE_EXPENSES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_TITLE + " TEXT NOT NULL, " +
                    COLUMN_AMOUNT + " REAL NOT NULL, " +
                    COLUMN_PAYER + " TEXT NOT NULL, " +
                    COLUMN_PARTICIPANTS + " TEXT NOT NULL, " +
                    COLUMN_DATE + " INTEGER NOT NULL, " +
                    COLUMN_CATEGORY + " TEXT DEFAULT 'General', " +
                    COLUMN_CONTEXT + " TEXT DEFAULT '', " +
                    COLUMN_RECEIPT_URI + " TEXT DEFAULT '', " +
                    COLUMN_NOTES + " TEXT DEFAULT ''" +
                    ");";

    public ExpenseDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(TABLE_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_CATEGORY + " TEXT DEFAULT 'General'");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_CONTEXT + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_RECEIPT_URI + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN " + COLUMN_NOTES + " TEXT DEFAULT ''");
        }
    }

    public long insertExpense(Expense expense) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, expense.getTitle());
        values.put(COLUMN_AMOUNT, expense.getAmount());
        values.put(COLUMN_PAYER, expense.getPayer());
        values.put(COLUMN_PARTICIPANTS, expense.getParticipants());
        values.put(COLUMN_DATE, expense.getDate());
        values.put(COLUMN_CATEGORY, expense.getCategory() == null ? "General" : expense.getCategory());
        values.put(COLUMN_CONTEXT, expense.getContext() == null ? "" : expense.getContext());
        values.put(COLUMN_RECEIPT_URI, expense.getReceiptUri() == null ? "" : expense.getReceiptUri());
        values.put(COLUMN_NOTES, expense.getNotes() == null ? "" : expense.getNotes());

        long id = db.insert(TABLE_EXPENSES, null, values);
        db.close();
        return id;
    }

    public List<Expense> getAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String sortOrder = COLUMN_DATE + " DESC";
        Cursor cursor = db.query(TABLE_EXPENSES, null, null, null, null, null, sortOrder);

        if (cursor.moveToFirst()) {
            do {
                Expense expense = new Expense();
                expense.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                expense.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)));
                expense.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT)));
                expense.setPayer(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PAYER)));
                expense.setParticipants(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PARTICIPANTS)));
                expense.setDate(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DATE)));
                
                int catIdx = cursor.getColumnIndex(COLUMN_CATEGORY);
                if (catIdx != -1) expense.setCategory(cursor.getString(catIdx));
                else expense.setCategory("General");
                
                int ctxIdx = cursor.getColumnIndex(COLUMN_CONTEXT);
                if (ctxIdx != -1) expense.setContext(cursor.getString(ctxIdx));
                else expense.setContext("");
                
                int rcpIdx = cursor.getColumnIndex(COLUMN_RECEIPT_URI);
                if (rcpIdx != -1) expense.setReceiptUri(cursor.getString(rcpIdx));
                else expense.setReceiptUri("");
                
                int noteIdx = cursor.getColumnIndex(COLUMN_NOTES);
                if (noteIdx != -1) expense.setNotes(cursor.getString(noteIdx));
                else expense.setNotes("");
                
                expenses.add(expense);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return expenses;
    }

    public List<String> getUniqueNames() {
        List<String> names = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " + COLUMN_PAYER + ", " + COLUMN_PARTICIPANTS + " FROM " + TABLE_EXPENSES, null);
        
        java.util.Set<String> uniqueNames = new java.util.HashSet<>();
        if (cursor.moveToFirst()) {
            do {
                String payer = cursor.getString(0);
                String participants = cursor.getString(1);
                
                if (payer != null && !payer.trim().isEmpty()) {
                    uniqueNames.add(payer.trim());
                }
                
                if (participants != null) {
                    String[] parts = participants.split(",");
                    for (String part : parts) {
                        String name = part.split(":")[0].trim();
                        if (!name.isEmpty()) {
                            uniqueNames.add(name);
                        }
                    }
                }
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        names.addAll(uniqueNames);
        return names;
    }

    public int updateExpense(Expense expense) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, expense.getTitle());
        values.put(COLUMN_AMOUNT, expense.getAmount());
        values.put(COLUMN_PAYER, expense.getPayer());
        values.put(COLUMN_PARTICIPANTS, expense.getParticipants());
        values.put(COLUMN_DATE, expense.getDate());
        values.put(COLUMN_CATEGORY, expense.getCategory() == null ? "General" : expense.getCategory());
        values.put(COLUMN_CONTEXT, expense.getContext() == null ? "" : expense.getContext());
        values.put(COLUMN_RECEIPT_URI, expense.getReceiptUri() == null ? "" : expense.getReceiptUri());
        values.put(COLUMN_NOTES, expense.getNotes() == null ? "" : expense.getNotes());

        int count = db.update(TABLE_EXPENSES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(expense.getId())});
        db.close();
        return count;
    }

    public void deleteExpense(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_EXPENSES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
    }
}
