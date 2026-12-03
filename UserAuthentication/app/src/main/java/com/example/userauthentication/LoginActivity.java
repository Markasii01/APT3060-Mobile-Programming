package com.example.userauthentication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Task B: Login Screen. */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilUsername, tilPassword;
    private TextInputEditText etUsername, etPassword;
    private CheckBox cbRememberMe;
    private TextView tvStatus;
    private AccountStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        store = new AccountStore(this);

        tilUsername = findViewById(R.id.tilLoginUsername);
        tilPassword = findViewById(R.id.tilLoginPassword);
        etUsername = findViewById(R.id.etLoginUsername);
        etPassword = findViewById(R.id.etLoginPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        tvStatus = findViewById(R.id.tvLoginStatus);

        // Pre-fill the username just registered, or the remembered one
        String username = getIntent().getStringExtra(RegisterActivity.EXTRA_USERNAME);
        if (username == null) {
            username = store.getRememberedUsername();
            cbRememberMe.setChecked(username != null);
        }
        if (username != null) {
            etUsername.setText(username);
            etPassword.requestFocus();
        }

        findViewById(R.id.btnLogin).setOnClickListener(v -> login());
        findViewById(R.id.tvForgotPassword).setOnClickListener(v ->
                Toast.makeText(this, "Please contact the ICT help desk to reset your password.",
                        Toast.LENGTH_LONG).show());
        findViewById(R.id.tvCreateAccount).setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });
    }

    private void login() {
        String username = etUsername.getText() == null ? "" : etUsername.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        // Empty fields are not accepted
        boolean valid = true;
        if (username.isEmpty()) {
            tilUsername.setError("Please enter your username");
            valid = false;
        } else {
            tilUsername.setError(null);
        }
        if (password.isEmpty()) {
            tilPassword.setError("Please enter your password");
            valid = false;
        } else {
            tilPassword.setError(null);
        }
        if (!valid) {
            showStatus("Please enter both your username and password.", false);
            return;
        }

        // Check the credentials against the registered account
        String fullName = store.login(username, password);
        if (fullName != null) {
            store.setRememberedUsername(cbRememberMe.isChecked() ? username : null);
            String message = "Login Successful! Welcome, " + fullName + ".";
            showStatus(message, true);
            new AlertDialog.Builder(this)
                    .setTitle("Login Successful")
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
        } else {
            etPassword.setText("");
            showStatus("Invalid Username or Password. Please try again.", false);
        }
    }

    private void showStatus(String message, boolean success) {
        tvStatus.setVisibility(View.VISIBLE);
        tvStatus.setText(message);
        tvStatus.setTextColor(getColor(success ? R.color.auth_green : R.color.auth_red));
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
