# Carryover: daily to-dos that roll over

An Android home screen widget and app. You tick tasks off during the day. At midnight the ticked ones clear, and anything you didn't finish carries over to the next day, marked "Carried over". Tasks can also repeat every day or on chosen weekdays; those come back on their days and never pile up.

- No account, no internet permission, no ads, no tracking. Tasks stay on the phone (in the app's private storage).
- Works on Android 8.0 (API 26) and later. Targets Android 16 (API 36).
- Light and dark mode. Text shared from other apps (Share → Carryover) becomes a task.

## What's in the folder

| Path | What it is |
|---|---|
| `app/src/main/java/com/crab4u/carryover/` | The Kotlin code: `TaskStore` (the tasks and the carry-over rules), `TodoWidgetProvider` (the widget and the midnight refresh), `TodoListService` (the widget's rows), `MainActivity` (the app screen), `AddTaskActivity` (the add dialog) |
| `app/src/main/res/` | Layouts, colours, strings (British English), icons |
| `store/` | `icon-512.png` and `feature-graphic-1024x500.png` for the Play listing, the listing text and the privacy policy |

## 1. Build it in Android Studio

1. Install Android Studio (free) from developer.android.com/studio.
2. Unzip this folder, then in Android Studio choose **File → Open** and pick the `carryover` folder.
3. Let it sync. It downloads Gradle and the Android tools the first time (a few minutes). If it offers to upgrade the Android Gradle Plugin or Kotlin, accept.
4. Plug in your phone with USB debugging on (or start an emulator) and press **Run ▶** to try it. Long-press your home screen → Widgets → Carryover to place the widget, or tap **Add widget** in the app.

**Before your first upload, decide on the app ID.** It is set to `com.crab4u.carryover` in `app/build.gradle.kts` (`applicationId` and `namespace`). Once it's on Google Play it can never change. If you change it, also rename the folder `java/com/crab4u/carryover` and the `package` line at the top of each `.kt` file to match (Android Studio's **Refactor → Rename** on the package does all of it).

## 2. Make the signed bundle (.aab)

1. **Build → Generate Signed App Bundle or APK → Android App Bundle → Next.**
2. **Create new…** key store. Save the `.jks` file and both passwords somewhere safe, such as your password manager. Don't commit the file to GitHub or email it.
3. Pick the **release** build and finish. The file appears at `app/release/app-release.aab`.

With **Play App Signing** (the default), Google keeps the real signing key and your key is only the "upload key". If you lose it, Google support can reset it.

For each update, raise `versionCode` (1 → 2 → 3) and `versionName` in `app/build.gradle.kts`, then build again.

## 3. Publish on Google Play

1. **Developer account.** Sign up at play.google.com/console. There's a one-off US$25 fee and an identity check. Pick a **personal** account, unless you have a registered business.
2. **Create app.** Name it "Carryover" (or your own name), choose "App" and "Free".
3. **Privacy policy.** Put `store/PRIVACY.md` on a public web page. A GitHub Pages page on your `crab4uin` account works, or a public Google Doc or Site. Paste the link in **Policy → App content → Privacy policy**.
4. **App content forms.** Use the answers in `store/LISTING.md`: data safety (no data collected or shared), ads (none), content rating questionnaire, target audience, and so on.
5. **Store listing.** Copy the text from `store/LISTING.md`, then upload `icon-512.png`, `feature-graphic-1024x500.png` and at least 2 phone screenshots. Take these on your phone once the widget is on your home screen with a few made-up tasks, never your own.
6. **Closed test first.** Google requires new personal accounts to run a closed test with **at least 12 testers opted in for 14 days in a row** before production. Upload the `.aab` under **Testing → Closed testing**, add your testers' Gmail addresses (family, friends, colleagues), and share the opt-in link with them.
7. After the 14 days, apply for **production access** in the dashboard, answer the questions about your test, then create a production release with the same `.aab` (or a newer one). The first review usually takes a few days.

## 4. Or share it from GitHub (APK download)

`.github/workflows/release.yml` builds the app on GitHub's servers and attaches a signed `Carryover-v1.0.apk` to a release. It needs four repository secrets (**Settings → Secrets and variables → Actions → New repository secret**):

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | Your `.jks` key file, turned into text (see below) |
| `STORE_PASSWORD` | The key store password |
| `KEY_ALIAS` | The key alias (Android Studio's default is `key0`) |
| `KEY_PASSWORD` | The key password |

Turning the key file into text, then paste it as the secret:

- **Windows (PowerShell):** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\to\carryover.jks")) | Set-Clipboard`
- **Mac:** `base64 -i ~/path/to/carryover.jks | pbcopy`

To publish a version, on the repository page choose **Releases → Draft a new release → Choose a tag**, type `v1.0`, then **Publish release**. A few minutes later the APK appears on that release. For later versions raise `versionCode` and `versionName` first, then publish `v1.1` and so on. Always sign with the same key, or people can't update.

### For people installing it

1. On your Android phone, open the release page and tap `Carryover-v1.0.apk`.
2. When asked, allow your browser to install unknown apps, then tap **Install**.
3. Long-press your home screen → **Widgets** → **Carryover**.

From 2027 Android only installs apps from developers registered with Google, unless people use a slower "advanced" install. Register the app in the Android Developer Console (or Play Console) to keep installs simple.

## How the carry-over works

- A one-off task shows every day until it is ticked. Once ticked, it stays (greyed out, with a filled tick) for the rest of that day, then clears after midnight.
- An open task from an earlier day shows "Carried over" and moves to the top of the one-offs.
- A repeating task shows only on its days. Its tick resets each day, and a missed day doesn't carry over.
- The widget asks Android for a refresh just after midnight (no special permission needed) and also refreshes every hour, when the clock or time zone changes, and on every tap.
