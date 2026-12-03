# Smart Reader – Text to Speech – APT 3060 Week 6

## Setup in Android Studio
1. **File → New → New Project → Empty Views Activity**
2. Name: `SmartReader`, Package: `com.example.smartreader`, Language: **Java**, Minimum SDK: API 24.
3. Copy these files into the same paths in your project, overwriting the existing `AndroidManifest.xml`, `MainActivity.java` and `activity_main.xml`:

```
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/smartreader/MainActivity.java
app/src/main/java/com/example/smartreader/TextChunker.java
app/src/main/java/com/example/smartreader/SavedTextStore.java
app/src/main/res/layout/activity_main.xml
app/src/main/res/values/sr_colors.xml
app/src/main/res/values/sr_styles.xml
app/src/main/res/drawable/   (all the .xml files in this folder)
```
4. **Run ▶**. Turn the emulator/phone volume up to hear the speech.

If you used a different package name, change the first line of the three Java files to match.

## Where each requirement is covered
| Requirement | Where |
|---|---|
| A1–A8 – title, large EditText, character counter, language Spinner, speed and pitch SeekBars, 6 buttons, status TextView | `activity_main.xml` (inside a ScrollView so it fits any screen size) |
| B(a) – start the engine when the app opens | `new TextToSpeech(this, this)` in `onCreate`, `onInit()` |
| B(b) – SPEAK | `speak()` |
| B(c) – language → `setLanguage(locale)` | Spinner listener + `applyLanguage()`. Options: English US/UK, French, Spanish, German, Swahili. Languages the phone can't speak are marked "(not installed)". |
| B(d) – `setSpeechRate()` / `setPitch()` | `applySpeechSettings()`. Each slider goes from 0.5x to 2.0x, with normal (1.0x) in the middle. A change is heard straight away while speaking. |
| B(e) – unavailable language / engine failure | `applyLanguage()` handles `LANG_MISSING_DATA` and `LANG_NOT_SUPPORTED`, explains why, offers "Install voice data", and switches back to the previous language. `onInit()` handles engine failure. |
| C(a) – empty check + chunking | `speak()` refuses empty text. `TextChunker.split()` breaks the text into sentences, each shorter than `getMaxSpeechInputLength()`. |
| C(b) – PAUSE (and RESUME) | Android has no `pause()`, so PAUSE stops the engine and remembers the current sentence and word. The button changes to RESUME, which continues from there. The status shows "Paused at part X of Y". |
| C(c) – STOP | `tts.stop()` in `stopSpeaking()` |
| C(d) – CLEAR | `clearText()`: empties the box, resets the counter to 0 and resets the status |
| C(e) – validation | Empty text, text with no letters or numbers, and unsupported characters (removed by `TextChunker.clean()`) all give a message instead of speaking |
| D – SAVE TEXT / LOAD TEXT | `SavedTextStore` (SharedPreferences, keeps up to 30 texts). LOAD shows a list with dates. Both show "saved/loaded successfully". |

The gear icon has: reset speed and pitch, open the phone's text-to-speech settings, and install voice data.

## Task E – what to demonstrate
1. Type or paste a paragraph → **SPEAK**
2. Choose **English (United Kingdom)** or **French** → **SPEAK**
3. Drag Speed to **Fast** and Pitch to **High** → **SPEAK** (then try Slow and Low)
4. **PAUSE** → **RESUME** → **STOP** while it's reading
5. **SAVE TEXT** → **CLEAR** → **LOAD TEXT**
6. **SPEAK** with an empty box, and pick **Swahili (Kenya)**. On most emulators it isn't installed, so you'll see the "Language unavailable" message.
