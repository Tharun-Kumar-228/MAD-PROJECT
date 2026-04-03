package com.example.expensesplitter;

public class Expense {
    private long id;
    private String title;
    private double amount;
    private String payer;
    private String participants;
    private long date; // Stored as Unix timestamp milliseconds
    private String category; // e.g. "Food 🍔"
    private String context; // e.g. "Weekend Trip"
    private String receiptUri; 
    private String notes;

    public Expense() {
    }

    public Expense(long id, String title, double amount, String payer, String participants, long date, String category, String context, String receiptUri, String notes) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.payer = payer;
        this.participants = participants;
        this.date = date;
        this.category = category;
        this.context = context;
        this.receiptUri = receiptUri;
        this.notes = notes;
    }
    
    // V2 Legacy Constructor
    public Expense(long id, String title, double amount, String payer, String participants, long date, String category) {
        this(id, title, amount, payer, participants, date, category, "", "", "");
    }
    
    // V1 Legacy mapping constructor for backward compat in old code 
    public Expense(long id, String title, double amount, String payer, String participants, long date) {
        this(id, title, amount, payer, participants, date, "General");
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPayer() {
        return payer;
    }

    public void setPayer(String payer) {
        this.payer = payer;
    }

    public String getParticipants() {
        return participants;
    }

    public void setParticipants(String participants) {
        this.participants = participants;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }
    
    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getContext() { return context; }
    public void setContext(String context) { this.context = context; }

    public String getReceiptUri() { return receiptUri; }
    public void setReceiptUri(String receiptUri) { this.receiptUri = receiptUri; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
