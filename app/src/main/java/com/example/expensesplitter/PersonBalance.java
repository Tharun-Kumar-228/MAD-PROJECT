package com.example.expensesplitter;

import java.util.ArrayList;
import java.util.List;

public class PersonBalance {
    private String personName;
    private List<String> debtsOwed = new ArrayList<>(); // Red list (You owe them)
    private List<String> amountsOwedToThem = new ArrayList<>(); // Green list (They owe you)
    
    // In our new architecture, this card represents the FRIEND.
    public PersonBalance(String name) {
        this.personName = name;
    }

    public void addAmountYouOweThem(double amount) {
        debtsOwed.add("You owe " + personName.trim() + ": ₹" + String.format("%.2f", amount));
    }

    public void addAmountTheyOweYou(double amount) {
        amountsOwedToThem.add(personName.trim() + " owes you: ₹" + String.format("%.2f", amount));
    }

    public String getPersonName() { return personName; }
    public List<String> getDebtsOwed() { return debtsOwed; }
    public List<String> getAmountsOwedToThem() { return amountsOwedToThem; }
    
    // Generates the shareable text for WhatsApp block
    public String generateShareText() {
        if(debtsOwed.isEmpty() && amountsOwedToThem.isEmpty()) return "We are all settled up!";
        StringBuilder sb = new StringBuilder();
        sb.append("Hi from Expense Splitter!\n\nOverview for ").append(personName).append(":\n");
        for(String d : amountsOwedToThem) { sb.append("✅ ").append(d).append("\n"); }
        for(String d : debtsOwed) { sb.append("❌ ").append(d).append("\n"); }
        sb.append("\nPlease settle up when you can! 💸");
        return sb.toString();
    }
}
