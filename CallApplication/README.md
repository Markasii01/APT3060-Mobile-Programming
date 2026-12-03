# My Call Application – APT 3060 Week 6

## Setup in Android Studio
1. **File → New → New Project → Empty Views Activity**
2. Name: `CallApplication`, Package: `com.example.callapplication`, Language: **Java**, Minimum SDK: API 24.
3. Copy these files into the same paths in your project, overwriting the existing `AndroidManifest.xml`, `MainActivity.java` and `activity_main.xml`:

```
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/callapplication/MainActivity.java
app/src/main/res/layout/activity_main.xml
app/src/main/res/values/call_colors.xml
app/src/main/res/values/call_styles.xml
app/src/main/res/drawable/   (all the .xml files in this folder)
```
4. **Run ▶**.

If you used a different package name, change the first line of `MainActivity.java` to match.

## Where each requirement is covered
| Requirement | Where |
|---|---|
| A1 – Title "My Call Application" | `tvTitle` in the blue header |
| A2 – Telephone number field | `etPhoneNumber` (EditText; the phone's own keyboard is disabled so digits come only from the custom keypad) |
| A3 – Keypad 0–9 | 3-column `GridLayout` (plus `*` and `#`, as in the mockup) |
| A4–A6 – CALL, CLEAR, SAVE | Green, red and orange buttons in a `LinearLayout` |
| B(a) – Digits join to form the number | `appendDigit()` |
| B(b) – CLEAR erases the number | `clearNumber()` (the ⊗ in the field deletes one digit; long-press it to clear all) |
| B(c) – CALL opens the dialler with the number | `Intent.ACTION_DIAL` + `tel:` URI in `callNumber()`. No CALL_PHONE permission is needed. Shows an error if the field is empty. |
| B(d) – SAVE stores the number | Saved locally (SharedPreferences) in `saveNumber()`, then offers **Add to Contacts** (`ACTION_INSERT`). Shows an error if the field is empty. Tap the clock icon in the header to see saved numbers and tap one to reuse it. |

## Task C – screenshots to take
1. A number typed on the keypad, e.g. 0712345678
2. After pressing **CLEAR**
3. The phone dialler opened by **CALL** with the number filled in
4. The "Number saved" dialog after **SAVE** (and the Saved Numbers list)
5. The empty-field error message
