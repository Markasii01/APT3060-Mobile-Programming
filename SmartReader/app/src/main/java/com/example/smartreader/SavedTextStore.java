package com.example.smartreader;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Task D: saves texts on the device using SharedPreferences.
 * Several texts can be kept; the most recently saved one is listed first.
 */
public class SavedTextStore {

    private static final String PREFS = "smart_reader_texts";
    private static final String KEY_TEXTS = "saved_texts";
    private static final int MAX_TEXTS = 30;

    public static final class SavedText {
        public final String text;
        public final long savedAt;

        SavedText(String text, long savedAt) {
            this.text = text;
            this.savedAt = savedAt;
        }
    }

    private final SharedPreferences prefs;

    public SavedTextStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<SavedText> getAll() {
        List<SavedText> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString(KEY_TEXTS, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                list.add(new SavedText(o.getString("text"), o.getLong("savedAt")));
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    /** Saves the text (moving an identical earlier copy to the top). Returns true on success. */
    public boolean save(String text) {
        List<SavedText> list = getAll();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).text.equals(text)) list.remove(i);
        }
        list.add(0, new SavedText(text, System.currentTimeMillis()));
        while (list.size() > MAX_TEXTS) list.remove(list.size() - 1);
        return write(list);
    }

    public void deleteAll() {
        prefs.edit().remove(KEY_TEXTS).apply();
    }

    private boolean write(List<SavedText> list) {
        try {
            JSONArray array = new JSONArray();
            for (SavedText s : list) {
                JSONObject o = new JSONObject();
                o.put("text", s.text);
                o.put("savedAt", s.savedAt);
                array.put(o);
            }
            return prefs.edit().putString(KEY_TEXTS, array.toString()).commit();
        } catch (JSONException e) {
            return false;
        }
    }
}
