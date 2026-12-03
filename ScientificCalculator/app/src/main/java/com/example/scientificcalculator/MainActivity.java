package com.example.scientificcalculator;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "calculator_prefs";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_MEMORY = "memory";
    private static final String KEY_HAS_MEMORY = "has_memory";
    private static final String KEY_DEGREES = "degrees";
    private static final int MAX_HISTORY = 50;

    private TextView tvExpression, tvResult, tvMemory, tvMode;
    private Button btnMode;

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();
    private final StringBuilder expression = new StringBuilder();

    /** History entries stored as "expression = result" (most recent first). */
    private final ArrayList<String> history = new ArrayList<>();

    private double memory = 0;
    private boolean hasMemory = false;
    private boolean justEvaluated = false;   // true right after "=" is pressed
    private String lastResult = "";          // last valid result shown

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvExpression = findViewById(R.id.tvExpression);
        tvResult = findViewById(R.id.tvResult);
        tvMemory = findViewById(R.id.tvMemory);
        tvMode = findViewById(R.id.tvMode);
        btnMode = findViewById(R.id.btnMode);

        loadSavedState();
        if (savedInstanceState != null) {
            expression.append(savedInstanceState.getString("expression", ""));
            lastResult = savedInstanceState.getString("result", "");
            tvResult.setText(lastResult.isEmpty() ? "" : "= " + lastResult);
            justEvaluated = savedInstanceState.getBoolean("justEvaluated", false);
        }

        // Every keypad button with a tag simply inserts that tag into the expression.
        GridLayout grid = findViewById(R.id.gridKeypad);
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            if (child.getTag() != null) {
                child.setOnClickListener(v -> insert((String) v.getTag()));
            }
        }

        // Control buttons
        findViewById(R.id.btnAC).setOnClickListener(v -> clearAll());
        findViewById(R.id.btnDEL).setOnClickListener(v -> deleteLast());
        findViewById(R.id.btnEquals).setOnClickListener(v -> calculate());
        findViewById(R.id.btnHistory).setOnClickListener(v -> showHistory());
        btnMode.setOnClickListener(v -> toggleAngleMode());

        // Memory buttons
        findViewById(R.id.btnMC).setOnClickListener(v -> memoryClear());
        findViewById(R.id.btnMR).setOnClickListener(v -> memoryRecall());
        findViewById(R.id.btnMPlus).setOnClickListener(v -> memoryAdd(1));
        findViewById(R.id.btnMMinus).setOnClickListener(v -> memoryAdd(-1));
        findViewById(R.id.btnMS).setOnClickListener(v -> memoryStore());

        updateDisplay();
        updateModeViews();
        updateMemoryIndicator();
    }

    // ------------------------------------------------------------------ input

    private void insert(String token) {
        boolean isBinaryOperator = isBinaryOperator(token) || token.equals("²");

        if (justEvaluated) {
            expression.setLength(0);
            // Continue from the previous answer if an operator is pressed, otherwise start fresh.
            if (isBinaryOperator && !lastResult.isEmpty()) {
                expression.append(wrapIfNegative(lastResult));
            }
            justEvaluated = false;
            tvResult.setText("");
        }

        char last = expression.length() > 0 ? expression.charAt(expression.length() - 1) : 0;

        if (isBinaryOperator(token)) {
            if (expression.length() == 0 && !token.equals("−")) {
                return;                                   // can't start with ×, ÷, %, ^, +
            }
            // Replace a trailing operator instead of stacking them (allow "×−" for negatives).
            if (isBinaryOperator(String.valueOf(last))) {
                if (!(token.equals("−") && !String.valueOf(last).equals("−"))) {
                    expression.deleteCharAt(expression.length() - 1);
                    if (expression.length() == 0 && !token.equals("−")) {
                        updateDisplay();
                        return;
                    }
                }
            }
        } else if (token.equals(".")) {
            if (currentNumberHasDot()) return;            // only one decimal point per number
            if (!Character.isDigit(last)) {
                expression.append('0');                   // ".5" becomes "0.5"
            }
        } else if (token.equals("²")) {
            if (expression.length() == 0) return;
        }

        expression.append(token);
        updateDisplay();
    }

    private boolean isBinaryOperator(String s) {
        return s.equals("+") || s.equals("−") || s.equals("×") || s.equals("÷")
                || s.equals("%") || s.equals("^");
    }

    private boolean currentNumberHasDot() {
        for (int i = expression.length() - 1; i >= 0; i--) {
            char c = expression.charAt(i);
            if (c == '.') return true;
            if (!Character.isDigit(c)) return false;
        }
        return false;
    }

    private String wrapIfNegative(String value) {
        return value.startsWith("-") ? "(" + value.replace("-", "−") + ")" : value;
    }

    // --------------------------------------------------------------- controls

    private void clearAll() {
        expression.setLength(0);
        lastResult = "";
        justEvaluated = false;
        tvResult.setText("");
        updateDisplay();
    }

    private void deleteLast() {
        if (justEvaluated) {
            justEvaluated = false;
            tvResult.setText("");
        }
        if (expression.length() == 0) return;

        // Delete whole function names like "sin(" in one press.
        String current = expression.toString();
        for (String fn : new String[]{"sin(", "cos(", "tan(", "log(", "ln("}) {
            if (current.endsWith(fn)) {
                expression.setLength(expression.length() - fn.length());
                updateDisplay();
                return;
            }
        }
        expression.deleteCharAt(expression.length() - 1);
        updateDisplay();
    }

    private void calculate() {
        String expr = expression.toString();
        if (expr.trim().isEmpty()) {
            showError("Please enter an expression first");
            return;
        }
        try {
            double value = evaluator.evaluate(expr);
            String result = ExpressionEvaluator.format(value);
            lastResult = result;
            tvResult.setTextColor(getColor(R.color.calc_accent));
            tvResult.setText("= " + result);
            addToHistory(expr + " = " + result);
            justEvaluated = true;
        } catch (ExpressionEvaluator.CalculatorException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            // Safety net: never crash on unexpected input.
            showError("Invalid expression");
        }
    }

    private void showError(String message) {
        tvResult.setTextColor(getColor(R.color.btn_clear));
        tvResult.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        lastResult = "";
    }

    private void toggleAngleMode() {
        evaluator.setDegreeMode(!evaluator.isDegreeMode());
        updateModeViews();
        saveState();
    }

    // ----------------------------------------------------------------- memory

    /** The number currently on screen: the last result, or the evaluated expression. */
    private Double currentValue() {
        if (!lastResult.isEmpty()) {
            try {
                return Double.parseDouble(lastResult);
            } catch (NumberFormatException ignored) {
            }
        }
        if (expression.length() > 0) {
            try {
                return evaluator.evaluate(expression.toString());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private void memoryClear() {
        memory = 0;
        hasMemory = false;
        updateMemoryIndicator();
        Toast.makeText(this, "Memory cleared", Toast.LENGTH_SHORT).show();
    }

    private void memoryRecall() {
        if (!hasMemory) {
            Toast.makeText(this, "Memory is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        String value = ExpressionEvaluator.format(memory);
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
            tvResult.setText("");
        }
        // Insert a multiplication sign if the recalled value follows a number or ")".
        if (expression.length() > 0) {
            char last = expression.charAt(expression.length() - 1);
            if (Character.isDigit(last) || last == ')' || last == 'π' || last == 'e' || last == '²') {
                expression.append('×');
            }
        }
        expression.append(wrapIfNegative(value));
        updateDisplay();
    }

    private void memoryAdd(int sign) {
        Double value = currentValue();
        if (value == null) {
            Toast.makeText(this, "No valid result to add to memory", Toast.LENGTH_SHORT).show();
            return;
        }
        memory += sign * value;
        hasMemory = true;
        updateMemoryIndicator();
        Toast.makeText(this, "Memory = " + ExpressionEvaluator.format(memory), Toast.LENGTH_SHORT).show();
    }

    private void memoryStore() {
        Double value = currentValue();
        if (value == null) {
            Toast.makeText(this, "No valid result to store", Toast.LENGTH_SHORT).show();
            return;
        }
        memory = value;
        hasMemory = true;
        updateMemoryIndicator();
        Toast.makeText(this, "Stored " + ExpressionEvaluator.format(memory), Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- history

    private void addToHistory(String entry) {
        if (!history.isEmpty() && history.get(0).equals(entry)) return;  // skip duplicates
        history.add(0, entry);
        while (history.size() > MAX_HISTORY) history.remove(history.size() - 1);
        saveState();
    }

    private void showHistory() {
        if (history.isEmpty()) {
            Toast.makeText(this, "No calculations yet", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = history.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Calculation History")
                .setItems(items, (dialog, which) -> reuseHistoryItem(items[which]))
                .setNegativeButton("Close", null)
                .setNeutralButton("Clear history", (dialog, which) -> {
                    history.clear();
                    saveState();
                    Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /** Loads a previous calculation back into the displays so it can be edited or reused. */
    private void reuseHistoryItem(String entry) {
        int split = entry.lastIndexOf(" = ");
        expression.setLength(0);
        expression.append(entry.substring(0, split));
        lastResult = entry.substring(split + 3);
        tvResult.setTextColor(getColor(R.color.calc_accent));
        tvResult.setText("= " + lastResult);
        justEvaluated = false;
        updateDisplay();
    }

    // ---------------------------------------------------------- display/state

    private void updateDisplay() {
        tvExpression.setText(expression.toString());
    }

    private void updateModeViews() {
        boolean deg = evaluator.isDegreeMode();
        btnMode.setText(deg ? "DEG" : "RAD");
        tvMode.setText(deg ? R.string.mode_deg : R.string.mode_rad);
    }

    private void updateMemoryIndicator() {
        tvMemory.setVisibility(hasMemory ? View.VISIBLE : View.INVISIBLE);
        tvMemory.setText(hasMemory ? "M = " + ExpressionEvaluator.format(memory) : "M");
        saveState();
    }

    private void saveState() {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        editor.putString(KEY_HISTORY, new JSONArray(history).toString());
        editor.putString(KEY_MEMORY, Double.toString(memory));
        editor.putBoolean(KEY_HAS_MEMORY, hasMemory);
        editor.putBoolean(KEY_DEGREES, evaluator.isDegreeMode());
        editor.apply();
    }

    private void loadSavedState() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        try {
            JSONArray array = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            for (int i = 0; i < array.length(); i++) history.add(array.getString(i));
        } catch (JSONException ignored) {
        }
        try {
            memory = Double.parseDouble(prefs.getString(KEY_MEMORY, "0"));
        } catch (NumberFormatException ignored) {
            memory = 0;
        }
        hasMemory = prefs.getBoolean(KEY_HAS_MEMORY, false);
        evaluator.setDegreeMode(prefs.getBoolean(KEY_DEGREES, true));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("expression", expression.toString());
        outState.putString("result", lastResult);
        outState.putBoolean("justEvaluated", justEvaluated);
    }
}
