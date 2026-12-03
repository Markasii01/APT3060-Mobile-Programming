# Scientific Calculator – APT 3060 Week 6

## Setup in Android Studio
1. **File → New → New Project → Empty Views Activity**
2. Name: `ScientificCalculator`, Package: `com.example.scientificcalculator`, Language: **Java**, Minimum SDK: API 24.
3. Copy the files from this folder into the same paths in your project (overwrite `MainActivity.java` and `activity_main.xml`):

```
app/src/main/java/com/example/scientificcalculator/MainActivity.java
app/src/main/java/com/example/scientificcalculator/ExpressionEvaluator.java
app/src/main/res/layout/activity_main.xml
app/src/main/res/values/styles.xml
app/src/main/res/values/calculator_colors.xml
app/src/main/res/values/calculator_strings.xml
app/src/main/res/drawable/display_background.xml
```
4. **Build → Rebuild Project**, then run on an emulator or phone.

If you used a different package name, change the first line (`package ...`) of both Java files to match.

## Where each task is covered
| Task | Where |
|---|---|
| A – UI (title, expression/result displays, digits, operators, sin/cos/tan/log/ln/√/x², π/e/()/./^, AC/DEL/=, memory) | `activity_main.xml` (LinearLayout + 5-column GridLayout), `styles.xml` |
| B – Arithmetic, scientific functions, constants, brackets, BODMAS | `ExpressionEvaluator.java` (recursive-descent parser) |
| C – MC/MR/M+/M−/MS, history (HIST button, tap to reuse), AC/DEL/= | `MainActivity.java` |
| D – Division by zero, √ of negative, log/ln of ≤ 0, invalid expressions, empty input | `ExpressionEvaluator.java` throws `CalculatorException`; `MainActivity.calculate()` shows the message in red + a Toast |
| E – Test cases | Trig uses **DEG** mode by default (toggle with the DEG/RAD button) |

## Task E – how to key in each test
| # | Keys | Result |
|---|---|---|
| 1 | 2 5 + 1 5 = | 40 |
| 2 | 1 0 0 − 3 5 = | 65 |
| 3 | 1 2 × 8 = | 96 |
| 4 | 1 4 4 ÷ 1 2 = | 12 |
| 5 | √ 8 1 = | 9 |
| 6 | 5 x² = | 25 |
| 7 | sin 3 0 ) = | 0.5 |
| 8 | cos 6 0 ) = | 0.5 |
| 9 | log 1 0 0 ) = | 2 |
| 10 | ( 1 0 + 5 ) × 4 = | 60 |

The closing bracket is optional: `sin(30` is closed automatically.

## Extra features
- Implicit multiplication: `2π`, `3(4+1)`, `2sin(30)`
- `xʸ` is right-associative (`2^3^2 = 512`); `−2^2 = −4`
- History and memory are saved between app launches (SharedPreferences)
- After `=`, pressing an operator continues from the answer; pressing a digit starts a new calculation
- DEL removes whole function names like `sin(` in one press
