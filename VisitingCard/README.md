# USIU-Africa Visiting Card – APT 3060 Lab Program 1

## Setup in Android Studio
1. **File → New → New Project → Empty Views Activity**
2. Name: `VisitingCard`, Package: `com.example.visitingcard`, Language: **Java**, Minimum SDK: API 24.  *(Task a)*
3. Copy these files into the same paths in your project (overwrite `MainActivity.java` and `activity_main.xml`):

```
app/src/main/java/com/example/visitingcard/MainActivity.java
app/src/main/res/layout/activity_main.xml
app/src/main/res/drawable/usiu_logo.png
app/src/main/res/drawable/card_background.xml
app/src/main/res/drawable/ic_location.xml
app/src/main/res/drawable/ic_phone.xml
app/src/main/res/drawable/ic_email.xml
app/src/main/res/values/card_colors.xml
app/src/main/res/values/card_strings.xml
```
4. Open `card_strings.xml` and put in the real designated mobile number and official email.
5. **Run ▶** on an emulator or phone and take your screenshot.  *(Task g)*

If you used a different package name, change the first line of `MainActivity.java` to match.

## Where each task is covered
| Task | Where |
|---|---|
| a – Java project, main Activity | `MainActivity.java` loads `activity_main.xml` |
| b – XML layout using RelativeLayout | Root `RelativeLayout` with the card as a centred inner `RelativeLayout`; every item is placed with `layout_below` |
| c – Logo in drawable, shown in ImageView | `drawable/usiu_logo.png` → `ivLogo` |
| d – Separate TextViews for each field | `tvInstitution`, `tvSchool`, `tvStaffName`, `tvDesignation`, `tvAddress`, `tvMobile`, `tvEmail` |
| e – 4dp divider View | `divider` (`layout_height="4dp"`, gold background) between the institution block and the staff block |
| f – Sizes, alignment, spacing, colours | USIU blue `#2B3990` and gold `#FFC20E`; centred header 20–22sp; contact rows 15sp with icons; white rounded card on a grey background |

Tapping the phone number opens the dialler and tapping the email opens the mail app (`android:autoLink`).
