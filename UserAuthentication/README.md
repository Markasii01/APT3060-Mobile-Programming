# User Authentication App – APT 3060 Week 8, Question 3

## Setup in Android Studio
1. **File → New → New Project → Empty Views Activity**
2. Name: `UserAuthentication`, Package: `com.example.userauthentication`, Language: **Java**, Minimum SDK: API 24.
3. Copy these files into the same paths in your project. Overwrite `AndroidManifest.xml`. You can leave the template's `MainActivity.java` and `activity_main.xml` alone; they're no longer used.

```
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/userauthentication/RegisterActivity.java
app/src/main/java/com/example/userauthentication/LoginActivity.java
app/src/main/java/com/example/userauthentication/AccountStore.java
app/src/main/res/layout/activity_register.xml
app/src/main/res/layout/activity_login.xml
app/src/main/res/values/auth_colors.xml
app/src/main/res/values/auth_styles.xml
app/src/main/res/drawable/   (all the .xml files in this folder)
```
4. **Run ▶**. The app opens on the Create Account screen.

If you used a different package name, change the first line of the three Java files to match.

## Where each requirement is covered
| Requirement | Where |
|---|---|
| A – 7 fields + Create Account button | `activity_register.xml` |
| A – no field left empty | `RegisterActivity.createAccount()` shows a red error under each empty field. It also checks the email format and rejects a username that's already taken. |
| A – confirmation, then go to Login automatically | Toast "Account created successfully!", then `LoginActivity` opens after 1.5 s with the username filled in |
| B – "Welcome Back!", "Please log in to your account.", username, password, Login button at the bottom | `activity_login.xml` (a weighted spacer pushes the button to the bottom) |
| B – check against the registered account | `AccountStore.login()`. Passwords are saved as a salted SHA-256 hash in SharedPreferences. |
| B – "Login Successful! Welcome, [Name]." | Green message + dialog |
| B – "Invalid Username or Password. Please try again." | Red message + toast |
| B – empty login fields not accepted | `LoginActivity.login()` |

Extras from the mockup: a show/hide password eye, Remember Me (keeps the username filled in next time), Forgot Password, an "Already have an account? Go to Login" link, and the "Secure • Reliable • Easy Access" badge.

## Task C – screenshots to take
1. Filled-in registration form → tap **Create Account** (shows the toast)
2. Login screen opening automatically
3. Correct username + password → "Login Successful! Welcome, …"
4. Wrong password → "Invalid Username or Password. Please try again."
5. Empty fields → error messages
