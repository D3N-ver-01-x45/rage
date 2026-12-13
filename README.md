# RAGE · Self Tracker

A private, offline fitness tracker for Android, written in Kotlin with Jetpack Compose.

- **Home**: GitHub-style training heatmap (last 20 weeks) and your day streak
- **Train**: log sessions (type, minutes, intensity Easy → Beast)
- **PRs**: log heavy sets, see estimated 1RM (Epley: `w × (1 + reps/30)`), NEW PR badges and a trend chart
- **Food**: calorie log with a daily target from Mifflin-St Jeor × activity level ± goal
- **Body**: body weight log with a trend chart, plus your profile

## Privacy

- No account, no login form. The app opens with your fingerprint, face or phone PIN.
- The database is encrypted (Room + SQLCipher, AES-256). Its key is random and wrapped by the Android Keystore.
- **No `INTERNET` permission**, so the app physically can't send anything anywhere.
- No notifications. Backups and phone-to-phone transfer are switched off.
- This repo holds **code only**. Your data stays on your phone.

## Build it on Linux Mint

Needs: JDK 21, Android SDK at `~/Android/Sdk` with `platform-tools`, `platforms;android-37` and `build-tools;36.0.0`.
If you only have android-36, Gradle downloads the Android 17 platform for you on the first build.

```bash
cd ~/KotlinAppProjects
git clone https://github.com/D3N-ver-01-x45/rage.git RageApp
cd RageApp
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

## Install on the phone (Redmi Note 14, HyperOS 3)

1. **Settings → About phone →** tap **HyperOS version** 7 times until it says you're a developer.
2. **Settings → Additional settings → Developer options →** turn on **USB debugging**
   (and **Install via USB** if HyperOS shows it; it may ask you to sign in to a Xiaomi account for that switch).
3. Plug the phone in with a data USB cable, then tap **Allow** on the "Allow USB debugging?" popup.
4. On the laptop:

```bash
~/Android/Sdk/platform-tools/adb devices      # your phone should show as "device"
~/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Project map

```
app/src/main/java/com/d3nver/rage/
├── MainActivity.kt        lock gate + screen holder
├── RageApp.kt             opens the encrypted database
├── data/                  Room tables (Entities.kt), queries (Daos.kt), database
├── domain/Calc.kt         Epley, Mifflin-St Jeor, streaks, heatmap (unit tested)
├── security/              database key (DbKey.kt), fingerprint/PIN lock (AppLock.kt)
└── ui/                    theme, shared components, one file per screen
```

Fonts are bundled under the SIL Open Font License (see `docs/font-licenses`): Rubik Distressed, Anton, Barlow, Barlow Condensed, JetBrains Mono.
