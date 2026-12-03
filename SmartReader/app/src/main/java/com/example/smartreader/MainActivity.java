package com.example.smartreader;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {

    /** Languages offered in the Spinner. Unavailable ones are labelled after the engine starts. */
    private static final String[] LANGUAGE_NAMES = {
            "English (United States)", "English (United Kingdom)", "French (France)",
            "Spanish (Spain)", "German (Germany)", "Swahili (Kenya)"};
    private static final Locale[] LANGUAGE_LOCALES = {
            Locale.US, Locale.UK, Locale.FRANCE,
            new Locale("es", "ES"), Locale.GERMANY, new Locale("sw", "KE")};

    private enum State { IDLE, SPEAKING, PAUSED }

    // Views
    private EditText etText;
    private TextView tvCharCount, tvSpeed, tvPitch, tvStatus;
    private Spinner spLanguage;
    private SeekBar sbSpeed, sbPitch;
    private MaterialButton btnSpeak, btnPause, btnStop;

    // Text-to-speech
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private int maxInputLength = 4000;
    private int currentLanguage = 0;          // index of the language in use
    private boolean ignoreSpinnerEvent = false;

    // Playback state (used for PAUSE/RESUME)
    private State state = State.IDLE;
    private String spokenText = "";           // cleaned text being read
    private List<TextChunker.Chunk> chunks = new ArrayList<>();
    private int[] chunkBaseOffset = new int[0];
    private volatile int currentChunk = 0;     // which sentence is being read
    private volatile int offsetInChunk = 0;    // how far into that sentence
    private volatile int generation = 0;       // ignores callbacks from stopped speech

    private SavedTextStore savedTextStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etText = findViewById(R.id.etText);
        tvCharCount = findViewById(R.id.tvCharCount);
        tvSpeed = findViewById(R.id.tvSpeed);
        tvPitch = findViewById(R.id.tvPitch);
        tvStatus = findViewById(R.id.tvStatus);
        spLanguage = findViewById(R.id.spLanguage);
        sbSpeed = findViewById(R.id.sbSpeed);
        sbPitch = findViewById(R.id.sbPitch);
        btnSpeak = findViewById(R.id.btnSpeak);
        btnPause = findViewById(R.id.btnPause);
        btnStop = findViewById(R.id.btnStop);

        savedTextStore = new SavedTextStore(this);

        setUpCharacterCounter();
        setUpLanguageSpinner(LANGUAGE_NAMES);
        setUpSeekBars();

        btnSpeak.setOnClickListener(v -> speak());
        btnPause.setOnClickListener(v -> togglePause());
        btnStop.setOnClickListener(v -> stopSpeaking(true));
        findViewById(R.id.btnClear).setOnClickListener(v -> clearText());
        findViewById(R.id.btnSaveText).setOnClickListener(v -> saveText());
        findViewById(R.id.btnLoadText).setOnClickListener(v -> loadText());
        findViewById(R.id.btnSettings).setOnClickListener(v -> showSettings());

        setControlsEnabled(false);
        setStatus("Starting the text-to-speech engine…", R.drawable.ic_status_speaking);

        // Task B(a): initialise the TTS engine when the app starts
        tts = new TextToSpeech(this, this);
    }

    // =====================================================================
    // Task B(a), B(e): engine start-up
    // =====================================================================

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) {
            ttsReady = false;
            setStatus("Text-to-speech engine failed to start. Install or enable a TTS engine in Settings.",
                    R.drawable.ic_status_error);
            new AlertDialog.Builder(this)
                    .setTitle("Text-to-speech unavailable")
                    .setMessage("This device's text-to-speech engine could not be started. "
                            + "Open the text-to-speech settings to install or enable one.")
                    .setPositiveButton("Open settings", (d, w) -> openTtsSettings())
                    .setNegativeButton("Close", null)
                    .show();
            return;
        }

        ttsReady = true;
        maxInputLength = Math.min(TextToSpeech.getMaxSpeechInputLength(), 3900);
        tts.setOnUtteranceProgressListener(progressListener);

        // Label languages the engine can't speak, so students see it before choosing
        String[] labels = new String[LANGUAGE_NAMES.length];
        for (int i = 0; i < labels.length; i++) {
            int availability = tts.isLanguageAvailable(LANGUAGE_LOCALES[i]);
            labels[i] = availability >= TextToSpeech.LANG_AVAILABLE
                    ? LANGUAGE_NAMES[i]
                    : LANGUAGE_NAMES[i] + " (not installed)";
        }
        setUpLanguageSpinner(labels);

        applySpeechSettings();
        // Start with English (US); if this phone can't speak it, use the first language it can
        int start = -1;
        for (int i = 0; i < LANGUAGE_LOCALES.length && start < 0; i++) {
            if (tts.isLanguageAvailable(LANGUAGE_LOCALES[i]) >= TextToSpeech.LANG_AVAILABLE) start = i;
        }
        if (start < 0) {
            setStatus("None of the listed languages is installed in this device's TTS engine.",
                    R.drawable.ic_status_error);
            applyLanguage(0);   // explains the problem and offers to install voice data
            return;
        }
        applyLanguage(start);
        ignoreSpinnerEvent = true;
        spLanguage.setSelection(start, false);
        spLanguage.post(() -> ignoreSpinnerEvent = false);
        setControlsEnabled(true);
        setStatus("Ready to convert text into speech.", R.drawable.ic_status_ok);
    }

    // =====================================================================
    // Task B(c): language selection
    // =====================================================================

    private void setUpLanguageSpinner(String[] labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        ignoreSpinnerEvent = true;
        spLanguage.setAdapter(adapter);
        spLanguage.setSelection(currentLanguage, false);
        spLanguage.post(() -> ignoreSpinnerEvent = false);

        spLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (ignoreSpinnerEvent || !ttsReady || position == currentLanguage) return;
                int previous = currentLanguage;
                if (applyLanguage(position)) {
                    setStatus("Language changed to " + LANGUAGE_NAMES[position] + ".", R.drawable.ic_status_ok);
                    restartIfSpeaking();
                } else {
                    // Unsupported: go back to the language that was working
                    ignoreSpinnerEvent = true;
                    spLanguage.setSelection(previous, false);
                    spLanguage.post(() -> ignoreSpinnerEvent = false);
                    applyLanguage(previous);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /** Sets the TTS language. Returns false (and explains why) if it can't be used. */
    private boolean applyLanguage(int index) {
        Locale locale = LANGUAGE_LOCALES[index];
        int result = tts.setLanguage(locale);
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            String reason = result == TextToSpeech.LANG_MISSING_DATA
                    ? "its voice data is not installed"
                    : "it is not supported by this device's TTS engine";
            setStatus(LANGUAGE_NAMES[index] + " is unavailable because " + reason + ".",
                    R.drawable.ic_status_error);
            new AlertDialog.Builder(this)
                    .setTitle("Language unavailable")
                    .setMessage(LANGUAGE_NAMES[index] + " can't be used because " + reason
                            + ".\n\nYou can try installing the voice data, or choose another language.")
                    .setPositiveButton("Install voice data", (d, w) -> installVoiceData())
                    .setNegativeButton("Choose another", null)
                    .show();
            return false;
        }
        currentLanguage = index;
        return true;
    }

    // =====================================================================
    // Task B(d): speed and pitch
    // =====================================================================

    private void setUpSeekBars() {
        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateSliderLabels();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                applySpeechSettings();
                setStatus("Speed " + format(rateFromProgress(sbSpeed.getProgress()))
                        + ", pitch " + format(rateFromProgress(sbPitch.getProgress())) + ".", R.drawable.ic_status_ok);
                restartIfSpeaking();   // hear the change straight away
            }
        };
        sbSpeed.setOnSeekBarChangeListener(listener);
        sbPitch.setOnSeekBarChangeListener(listener);
        updateSliderLabels();
    }

    /** SeekBar 0–150 maps to 0.5x–2.0x; the middle (50) is normal speed 1.0x. */
    private static float rateFromProgress(int progress) {
        return 0.5f + progress / 100f;
    }

    private void applySpeechSettings() {
        if (tts == null) return;
        tts.setSpeechRate(rateFromProgress(sbSpeed.getProgress()));
        tts.setPitch(rateFromProgress(sbPitch.getProgress()));
    }

    private void updateSliderLabels() {
        float rate = rateFromProgress(sbSpeed.getProgress());
        float pitch = rateFromProgress(sbPitch.getProgress());
        tvSpeed.setText("Speech Speed: " + describe(rate, "Slow", "Fast") + " (" + format(rate) + ")");
        tvPitch.setText("Speech Pitch: " + describe(pitch, "Low", "High") + " (" + format(pitch) + ")");
    }

    private static String describe(float value, String low, String high) {
        if (value < 0.75f) return "Very " + low;
        if (value < 0.95f) return low;
        if (value <= 1.05f) return "Normal";
        if (value <= 1.5f) return high;
        return "Very " + high;
    }

    private static String format(float value) {
        return String.format(Locale.US, "%.1fx", value);
    }

    // =====================================================================
    // Task C(a), C(e): SPEAK with validation and chunking
    // =====================================================================

    private void speak() {
        if (!ttsReady) {
            showError("The text-to-speech engine is not ready, so the text can't be read.");
            return;
        }
        String raw = etText.getText().toString();
        if (raw.trim().isEmpty()) {
            etText.setError("Please enter some text");
            showError("Please enter or paste some text before pressing SPEAK.");
            return;
        }

        String cleaned = TextChunker.clean(raw);
        if (!TextChunker.hasSpeakableContent(cleaned)) {
            showError("The text has no letters or numbers to read out. Please enter readable text.");
            return;
        }

        spokenText = cleaned;
        chunks = TextChunker.split(cleaned, maxInputLength, LANGUAGE_LOCALES[currentLanguage]);
        chunkBaseOffset = new int[chunks.size()];
        applySpeechSettings();
        speakFrom(0, 0);

        String note = cleaned.equals(raw) ? "" : " Some unsupported characters were skipped.";
        String parts = chunks.size() > 1 ? " (" + chunks.size() + " parts)" : "";
        setStatus("Speaking…" + parts + note, R.drawable.ic_status_speaking);
    }

    /** Queues the chunks from the given sentence and position onwards. */
    private void speakFrom(int chunkIndex, int offset) {
        // Skip past a sentence that was already finished when paused
        while (chunkIndex < chunks.size() && offset >= chunks.get(chunkIndex).length()) {
            chunkIndex++;
            offset = 0;
        }
        if (chunkIndex >= chunks.size()) {
            setState(State.IDLE);
            setStatus("Finished reading the text.", R.drawable.ic_status_ok);
            return;
        }
        int gen = ++generation;
        currentChunk = chunkIndex;
        offsetInChunk = offset;

        for (int i = chunkIndex; i < chunks.size(); i++) {
            TextChunker.Chunk c = chunks.get(i);
            int base = (i == chunkIndex) ? Math.min(offset, c.length()) : 0;
            chunkBaseOffset[i] = base;
            String piece = spokenText.substring(c.start + base, c.end);
            int queueMode = (i == chunkIndex) ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
            int result = tts.speak(piece, queueMode, null, gen + "_" + i);
            if (result == TextToSpeech.ERROR) {
                showError("The text could not be sent to the speech engine. Please try again.");
                setState(State.IDLE);
                return;
            }
        }
        setState(State.SPEAKING);
    }

    private final UtteranceProgressListener progressListener = new UtteranceProgressListener() {
        @Override
        public void onStart(String utteranceId) {
            int[] id = parse(utteranceId);
            if (id == null || id[0] != generation) return;
            currentChunk = id[1];
            offsetInChunk = chunkBaseOffset[id[1]];
            runOnUiThread(() -> setStatus("Speaking part " + (id[1] + 1) + " of " + chunks.size() + "…",
                    R.drawable.ic_status_speaking));
        }

        @Override
        public void onRangeStart(String utteranceId, int start, int end, int frame) {
            int[] id = parse(utteranceId);
            if (id == null || id[0] != generation) return;
            offsetInChunk = chunkBaseOffset[id[1]] + start;   // remember the current word for RESUME
        }

        @Override
        public void onDone(String utteranceId) {
            int[] id = parse(utteranceId);
            if (id == null || id[0] != generation) return;
            if (id[1] >= chunks.size() - 1) {
                runOnUiThread(() -> {
                    setState(State.IDLE);
                    setStatus("Finished reading the text.", R.drawable.ic_status_ok);
                });
            }
        }

        @Override
        public void onError(String utteranceId) {
            onError(utteranceId, TextToSpeech.ERROR);
        }

        @Override
        public void onError(String utteranceId, int errorCode) {
            int[] id = parse(utteranceId);
            if (id == null || id[0] != generation) return;
            runOnUiThread(() -> {
                setState(State.IDLE);
                showError("The speech engine couldn't read part of the text (error " + errorCode
                        + "). Try another language or shorter text.");
            });
        }

        private int[] parse(String utteranceId) {
            try {
                String[] parts = utteranceId.split("_");
                return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
            } catch (Exception e) {
                return null;
            }
        }
    };

    // =====================================================================
    // Task C(b), C(c): PAUSE / RESUME and STOP
    // =====================================================================

    /**
     * Android's TextToSpeech has no pause(), so PAUSE stops the engine and remembers the
     * current sentence and word; RESUME continues from that point.
     */
    private void togglePause() {
        if (state == State.SPEAKING) {
            generation++;                 // ignore callbacks from the speech being interrupted
            tts.stop();
            setState(State.PAUSED);
            setStatus("Paused at part " + (currentChunk + 1) + " of " + chunks.size()
                    + ". Tap RESUME to continue.", R.drawable.ic_status_paused);
        } else if (state == State.PAUSED) {
            applySpeechSettings();
            speakFrom(currentChunk, offsetInChunk);
            setStatus("Resumed speaking…", R.drawable.ic_status_speaking);
        } else {
            showError("Nothing is playing. Press SPEAK first.");
        }
    }

    private void stopSpeaking(boolean showMessage) {
        boolean wasActive = state != State.IDLE;
        generation++;
        if (tts != null) tts.stop();     // stops speech immediately and empties the queue
        setState(State.IDLE);
        if (showMessage) {
            if (wasActive) setStatus("Speech stopped.", R.drawable.ic_status_ok);
            else showError("Nothing is playing to stop.");
        }
    }

    /** Re-speaks from the current word so a new speed, pitch or language is heard at once. */
    private void restartIfSpeaking() {
        if (state == State.SPEAKING) {
            speakFrom(currentChunk, offsetInChunk);
        }
    }

    private void setState(State newState) {
        state = newState;
        if (newState == State.PAUSED) {
            btnPause.setText("Resume");
            btnPause.setIconResource(R.drawable.ic_play);
        } else {
            btnPause.setText("Pause");
            btnPause.setIconResource(R.drawable.ic_pause);
        }
    }

    // =====================================================================
    // Task C(d): CLEAR and character counter
    // =====================================================================

    private void setUpCharacterCounter() {
        etText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                int length = s.length();
                String extra = length > maxInputLength ? "  •  will be read in parts" : "";
                tvCharCount.setText("Characters: " + length + extra);
                // Editing a paused text means the saved position no longer fits it
                if (state == State.PAUSED) {
                    setState(State.IDLE);
                    setStatus("Text changed. Press SPEAK to read it from the start.", R.drawable.ic_status_ok);
                }
            }
        });
    }

    private void clearText() {
        stopSpeaking(false);
        etText.setText("");
        etText.setError(null);
        tvCharCount.setText("Characters: 0");
        setStatus(ttsReady ? "Text cleared. Ready to convert text into speech."
                : "Text cleared.", R.drawable.ic_status_ok);
    }

    // =====================================================================
    // Task D: SAVE TEXT / LOAD TEXT
    // =====================================================================

    private void saveText() {
        String text = etText.getText().toString();
        if (text.trim().isEmpty()) {
            showError("There is no text to save. Please enter some text first.");
            return;
        }
        if (savedTextStore.save(text)) {
            String message = "Text saved successfully (" + text.length() + " characters).";
            setStatus(message, R.drawable.ic_status_ok);
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        } else {
            showError("The text could not be saved. Please try again.");
        }
    }

    private void loadText() {
        List<SavedTextStore.SavedText> saved = savedTextStore.getAll();
        if (saved.isEmpty()) {
            showError("No saved text yet. Use SAVE TEXT first.");
            return;
        }
        String[] items = new String[saved.size()];
        for (int i = 0; i < saved.size(); i++) {
            SavedTextStore.SavedText s = saved.get(i);
            String preview = s.text.replace('\n', ' ').trim();
            if (preview.length() > 45) preview = preview.substring(0, 45) + "…";
            items[i] = preview + "\n" + DateFormat.format("dd MMM yyyy, HH:mm", s.savedAt);
        }
        new AlertDialog.Builder(this)
                .setTitle("Load saved text")
                .setItems(items, (d, which) -> {
                    stopSpeaking(false);
                    String text = saved.get(which).text;
                    etText.setText(text);
                    etText.setSelection(text.length());
                    String message = "Text loaded successfully (" + text.length() + " characters).";
                    setStatus(message, R.drawable.ic_status_ok);
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Delete all", (d, w) -> new AlertDialog.Builder(this)
                        .setMessage("Delete all saved texts?")
                        .setPositiveButton("Delete", (d2, w2) -> {
                            savedTextStore.deleteAll();
                            setStatus("All saved texts deleted.", R.drawable.ic_status_ok);
                        })
                        .setNegativeButton("Cancel", null)
                        .show())
                .show();
    }

    // =====================================================================
    // Settings (gear icon)
    // =====================================================================

    private void showSettings() {
        String[] options = {"Reset speed and pitch to normal", "Open text-to-speech settings",
                "Install voice data"};
        new AlertDialog.Builder(this)
                .setTitle("Speech settings")
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        sbSpeed.setProgress(50);
                        sbPitch.setProgress(50);
                        applySpeechSettings();
                        restartIfSpeaking();
                        setStatus("Speed and pitch reset to normal.", R.drawable.ic_status_ok);
                    } else if (which == 1) {
                        openTtsSettings();
                    } else {
                        installVoiceData();
                    }
                })
                .show();
    }

    private void openTtsSettings() {
        try {
            startActivity(new Intent("com.android.settings.TTS_SETTINGS"));
        } catch (ActivityNotFoundException e) {
            showError("Text-to-speech settings could not be opened on this device.");
        }
    }

    private void installVoiceData() {
        try {
            startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));
        } catch (ActivityNotFoundException e) {
            showError("Voice data can't be installed from here. Check Settings → Text-to-speech.");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private void setControlsEnabled(boolean enabled) {
        btnSpeak.setEnabled(enabled);
        btnPause.setEnabled(enabled);
        btnStop.setEnabled(enabled);
        spLanguage.setEnabled(enabled);
    }

    private void setStatus(String message, @DrawableRes int icon) {
        tvStatus.setText(message);
        tvStatus.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        tvStatus.setTextColor(getColor(icon == R.drawable.ic_status_error ? R.color.sr_red : R.color.sr_text));
    }

    private void showError(String message) {
        setStatus(message, R.drawable.ic_status_error);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();     // release the engine
        }
        super.onDestroy();
    }
}
