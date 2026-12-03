package com.example.userauthentication;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Saves registered student accounts on the device (SharedPreferences).
 * Each account is stored under its username; the password is stored as a
 * salted SHA-256 hash, never as plain text.
 */
public class AccountStore {

    private static final String PREFS = "student_accounts";
    private static final String KEY_REMEMBERED = "remembered_username";

    private final SharedPreferences prefs;

    public AccountStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(String username) {
        return "user_" + username.trim().toLowerCase(Locale.ROOT);
    }

    public boolean usernameExists(String username) {
        return prefs.contains(key(username));
    }

    /** Saves a new account. Returns false if the username is already taken. */
    public boolean register(String fullName, String studentId, String school, String department,
                            String email, String username, String password) {
        if (usernameExists(username)) return false;
        try {
            String salt = newSalt();
            JSONObject account = new JSONObject();
            account.put("fullName", fullName);
            account.put("studentId", studentId);
            account.put("school", school);
            account.put("department", department);
            account.put("email", email);
            account.put("username", username);
            account.put("salt", salt);
            account.put("passwordHash", hash(password, salt));
            prefs.edit().putString(key(username), account.toString()).apply();
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    /** Returns the student's full name if the credentials match, otherwise null. */
    public String login(String username, String password) {
        String json = prefs.getString(key(username), null);
        if (json == null) return null;
        try {
            JSONObject account = new JSONObject(json);
            String expected = account.getString("passwordHash");
            String actual = hash(password, account.getString("salt"));
            return expected.equals(actual) ? account.getString("fullName") : null;
        } catch (JSONException e) {
            return null;
        }
    }

    public void setRememberedUsername(String username) {
        if (username == null) prefs.edit().remove(KEY_REMEMBERED).apply();
        else prefs.edit().putString(KEY_REMEMBERED, username).apply();
    }

    public String getRememberedUsername() {
        return prefs.getString(KEY_REMEMBERED, null);
    }

    private static String newSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    private static String hash(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] out = digest.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return toHex(out);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
