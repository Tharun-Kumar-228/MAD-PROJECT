package com.example.expensesplitter;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.annotation.NonNull;
import android.view.Menu;
import android.view.MenuItem;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerViewExpenses;
    private ExpenseAdapter adapter;
    private ExpenseDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        dbHelper = new ExpenseDbHelper(this);
        recyclerViewExpenses = findViewById(R.id.recyclerViewExpenses);
        recyclerViewExpenses.setLayoutManager(new LinearLayoutManager(this));

        ExtendedFloatingActionButton fabAddExpense = findViewById(R.id.fabAddExpense);
        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            startActivity(intent);
        });

        Button btnViewBalances = findViewById(R.id.btnViewBalances);
        btnViewBalances.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, BalancesActivity.class);
            startActivity(intent);
        });

        loadExpenses();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_analytics) {
            Intent intent = new Intent(this, AnalyticsActivity.class);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses(); // Refresh list when returning to activity
    }

    private void loadExpenses() {
        List<Expense> expenses = dbHelper.getAllExpenses();
        if (adapter == null) {
            adapter = new ExpenseAdapter(expenses, expense -> { // Keeping long click as double option
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Delete Expense")
                        .setMessage("Are you sure you want to delete this expense?")
                        .setPositiveButton("Yes", (dialog, which) -> {
                            dbHelper.deleteExpense(expense.getId());
                            loadExpenses();
                        })
                        .setNegativeButton("No", null)
                        .show();
            });
            recyclerViewExpenses.setAdapter(adapter);

            new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
                @Override
                public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                    return false;
                }

                @Override
                public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                    int position = viewHolder.getAdapterPosition();
                    Expense expense = adapter.getExpenseAt(position);
                    
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Delete Expense")
                            .setMessage("Are you sure you want to delete this expense?")
                            .setPositiveButton("Yes", (dialog, which) -> {
                                dbHelper.deleteExpense(expense.getId());
                                loadExpenses();
                            })
                            .setNegativeButton("No", (dialog, which) -> {
                                adapter.notifyItemChanged(position); // Revert swipe
                            })
                            .setOnCancelListener(dialog -> adapter.notifyItemChanged(position))
                            .show();
                }
            }).attachToRecyclerView(recyclerViewExpenses);
        } else {
            adapter.updateExpenses(expenses);
        }
        
        android.view.View emptyState = findViewById(R.id.layoutEmptyState);
        if (emptyState != null) {
            emptyState.setVisibility(expenses.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
        }
    }
}