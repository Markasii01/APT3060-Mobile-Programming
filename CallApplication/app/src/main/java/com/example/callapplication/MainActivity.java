package com.example.callapplication;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "call_app_prefs";
    private static final String KEY_SAVED = "saved_numbers";
    private static final int MAX_SAVED = 50;

    private EditText etPhoneNumber;
    private TextView tvStatus;
    private final ArrayList<String> savedNumbers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        tvStatus = findViewById(R.id.tvStatus);
        loadSavedNumbers();

        // a) Numeric keypad: each key adds its digit to the number
        int[] keyIds = {R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4, R.id.btn5,
                R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9, R.id.btnStar, R.id.btnHash};
        for (int id : keyIds) {
            Button key = findViewById(id);
            key.setOnClickListener(v -> appendDigit(key.getText().toString()));
        }

        findViewById(R.id.btnBackspace).setOnClickListener(v -> deleteLastDigit());
        findViewById(R.id.btnBackspace).setOnLongClickListener(v -> {
            clearNumber();
            return true;
        });

        findViewById(R.id.btnClear).setOnClickListener(v -> clearNumber());   // b) CLEAR
        findViewById(R.id.btnCall).setOnClickListener(v -> callNumber());     // c) CALL
        findViewById(R.id.btnSave).setOnClickListener(v -> saveNumber());     // d) SAVE
        findViewById(R.id.btnSavedNumbers).setOnClickListener(v -> showSavedNumbers());
    }

    // ------------------------------------------------------------ keypad

    private void appendDigit(String digit) {
        if (getNumber().length() >= 15) {
            setStatus("A telephone number can have at most 15 digits.", false);
            return;
        }
        etPhoneNumber.append(digit);
        setStatus("Enter a phone number and choose an action.", true);
    }

    private void deleteLastDigit() {
        String number = getNumber();
        if (!number.isEmpty()) {
            etPhoneNumber.setText(number.substring(0, number.length() - 1));
        }
    }

    private String getNumber() {
        return etPhoneNumber.getText().toString().trim();
    }

    // ------------------------------------------------------------ CLEAR

    private void clearNumber() {
        etPhoneNumber.setText("");
        setStatus("Number cleared. Enter a new phone number.", true);
    }

    // ------------------------------------------------------------ CALL

    private void callNumber() {
        String number = getNumber();
        if (number.isEmpty()) {
            showError("Please enter a telephone number before calling.");
            return;
        }
        // ACTION_DIAL opens the phone dialler with the number filled in (no permission needed).
        // Uri.encode makes * and # safe to pass in a tel: URI.
        Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)));
        try {
            startActivity(dialIntent);
            setStatus("Opening the dialler for " + number + "…", true);
        } catch (ActivityNotFoundException e) {
            showError("No dialler app was found on this device.");
        }
    }

    // ------------------------------------------------------------ SAVE

    private void saveNumber() {
        String number = getNumber();
        if (number.isEmpty()) {
            showError("Please enter a telephone number before saving.");
            return;
        }

        // Store locally for future reference (most recent first, no duplicates)
        savedNumbers.remove(number);
        savedNumbers.add(0, number);
        while (savedNumbers.size() > MAX_SAVED) savedNumbers.remove(savedNumbers.size() - 1);
        storeSavedNumbers();
        setStatus("Saved " + number + " to your saved numbers.", true);

        // Offer to add it to the phone's Contacts as well
        new AlertDialog.Builder(this)
                .setTitle("Number saved")
                .setMessage(number + " has been saved in the app.\n\nWould you also like to add it to your Contacts?")
                .setPositiveButton("Add to Contacts", (d, w) -> addToContacts(number))
                .setNegativeButton("Not now", null)
                .show();
    }

    private void addToContacts(String number) {
        Intent intent = new Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI);
        intent.putExtra(ContactsContract.Intents.Insert.PHONE, number);
        intent.putExtra(ContactsContract.Intents.Insert.PHONE_TYPE,
                ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            showError("No Contacts app was found. The number is still saved in this app.");
        }
    }

    private void showSavedNumbers() {
        if (savedNumbers.isEmpty()) {
            Toast.makeText(this, "No saved numbers yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = savedNumbers.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Saved Numbers")
                .setItems(items, (d, which) -> {
                    etPhoneNumber.setText(items[which]);
                    setStatus("Loaded " + items[which] + ". Tap CALL to dial it.", true);
                })
                .setNegativeButton("Close", null)
                .setNeutralButton("Delete all", (d, w) -> {
                    savedNumbers.clear();
                    storeSavedNumbers();
                    setStatus("All saved numbers deleted.", true);
                })
                .show();
    }

    private void loadSavedNumbers() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        try {
            JSONArray array = new JSONArray(prefs.getString(KEY_SAVED, "[]"));
            for (int i = 0; i < array.length(); i++) savedNumbers.add(array.getString(i));
        } catch (JSONException ignored) {
        }
    }

    private void storeSavedNumbers() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_SAVED, new JSONArray(savedNumbers).toString())
                .apply();
    }

    // ------------------------------------------------------------ feedback

    private void showError(String message) {
        setStatus(message, false);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void setStatus(String message, boolean ok) {
        tvStatus.setText(message);
        tvStatus.setCompoundDrawablesRelativeWithIntrinsicBounds(
                ok ? R.drawable.ic_check_circle : R.drawable.ic_error, 0, 0, 0);
        tvStatus.setTextColor(getColor(ok ? R.color.text_dark : R.color.call_red));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("number", getNumber());
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        etPhoneNumber.setText(savedInstanceState.getString("number", ""));
    }
}
