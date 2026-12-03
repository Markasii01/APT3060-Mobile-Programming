package com.example.userauthentication;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Task A: Account Creation Screen. */
public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "username";

    private TextInputLayout tilFullName, tilStudentId, tilSchool, tilDepartment,
            tilEmail, tilUsername, tilPassword;
    private TextInputEditText etFullName, etStudentId, etSchool, etDepartment,
            etEmail, etUsername, etPassword;
    private Button btnCreateAccount;
    private AccountStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        store = new AccountStore(this);

        tilFullName = findViewById(R.id.tilFullName);
        tilStudentId = findViewById(R.id.tilStudentId);
        tilSchool = findViewById(R.id.tilSchool);
        tilDepartment = findViewById(R.id.tilDepartment);
        tilEmail = findViewById(R.id.tilEmail);
        tilUsername = findViewById(R.id.tilUsername);
        tilPassword = findViewById(R.id.tilPassword);

        etFullName = findViewById(R.id.etFullName);
        etStudentId = findViewById(R.id.etStudentId);
        etSchool = findViewById(R.id.etSchool);
        etDepartment = findViewById(R.id.etDepartment);
        etEmail = findViewById(R.id.etEmail);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        btnCreateAccount.setOnClickListener(v -> createAccount());

        findViewById(R.id.goToLogin).setOnClickListener(v -> openLogin(null));
    }

    private void createAccount() {
        String fullName = text(etFullName);
        String studentId = text(etStudentId);
        String school = text(etSchool);
        String department = text(etDepartment);
        String email = text(etEmail);
        String username = text(etUsername);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        // Validate: no field may be left empty
        boolean valid = true;
        valid &= required(tilFullName, fullName, "Please enter your full name");
        valid &= required(tilStudentId, studentId, "Please enter your student ID number");
        valid &= required(tilSchool, school, "Please enter your school");
        valid &= required(tilDepartment, department, "Please enter your department or major");
        valid &= required(tilEmail, email, "Please enter your email address");
        valid &= required(tilUsername, username, "Please choose a username");
        valid &= required(tilPassword, password.trim(), "Please create a password");

        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Please enter a valid email address");
            valid = false;
        }
        if (!username.isEmpty() && store.usernameExists(username)) {
            tilUsername.setError("This username is already taken");
            valid = false;
        }

        if (!valid) {
            Toast.makeText(this, "Please fill in all the required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!store.register(fullName, studentId, school, department, email, username, password)) {
            Toast.makeText(this, "Could not create the account. Please try again.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Confirmation message, then go to the Login Screen automatically
        Toast.makeText(this, "Account created successfully! Please log in.", Toast.LENGTH_LONG).show();
        btnCreateAccount.setEnabled(false);
        new Handler(Looper.getMainLooper()).postDelayed(() -> openLogin(username), 1500);
    }

    private void openLogin(String username) {
        Intent intent = new Intent(this, LoginActivity.class);
        if (username != null) intent.putExtra(EXTRA_USERNAME, username);
        startActivity(intent);
        if (username != null) finish();   // after registering, Back should not return to the form
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private static boolean required(TextInputLayout layout, String value, String error) {
        if (value.isEmpty()) {
            layout.setError(error);
            return false;
        }
        layout.setError(null);
        return true;
    }
}
