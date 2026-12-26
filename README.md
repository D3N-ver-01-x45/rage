# RAGE · Self Tracker

A private, offline fitness tracker for Android, written in Kotlin with Jetpack Compose.

A Helm Soldier mascot lives on every page and reacts to what you log.

<p><img src="docs/screenshots/home.png" width="150" alt="Home"> <img src="docs/screenshots/train.png" width="150" alt="Train"> <img src="docs/screenshots/lifts.png" width="150" alt="Lifts"> <img src="docs/screenshots/food.png" width="150" alt="Food"> <img src="docs/screenshots/pr.png" width="150" alt="New PR"> <img src="docs/screenshots/coach.png" width="150" alt="Coach"> <img src="docs/screenshots/splits.png" width="150" alt="Splits"> <img src="docs/screenshots/muscles.png" width="150" alt="Muscles"></p>
<sub>Screens show made-up sample data.</sub>

- **Home**: your day streak, this week as seven flames, a training heatmap colored from light yellow to deep red by how the day compares with your own usual day, the coach, and your medal wall
- **Train**: log sessions (type, minutes, intensity Easy → Beast) and see your minutes per week
- **Library**: 14 training splits, 26 muscles with isolation and compound exercises, the intensity matrix and the studies behind it all
- **Lifts**: log sets with optional RIR (reps in reserve), see estimated 1RM (Epley: `w × (1 + reps/30)`), NEW PR badges and a trend chart
- **Food**: calorie log with a daily target from Mifflin-St Jeor × activity level ± goal
- **Body**: body weight log with a trend chart, plus your profile

## How the coach works

`domain/Load.kt` scores a day as effort × minutes. Effort comes from the session's intensity or from each set's RIR. The color compares that score with your middle training day of the last 4 weeks.

`domain/Coach.kt` turns the log into one piece of advice a day, with the numbers that set it off and the study behind it. It never forbids training, predicts injuries or diagnoses anything. The cutoffs are this app's own picks. The studies and their limits are in `domain/Science.kt` and inside the app. It is training advice, not medical advice.

## The Rage Lottie library

Every moving picture in the app is an original [Lottie](https://airbnb.io/lottie/) file in `app/src/main/res/raw`:

- `mascot_*`: 11 moods of the Helm Soldier
- `icon_*`: 32 icons, 14 of them for training splits, that move once when you tap them
- `muscle_*`: 26 muscles on a front or back body: 13 groups and 13 isolation targets

They are drawn by small Python scripts with no dependencies, so you can change a pose or add an icon in code:

```bash
python3 tools/lottie/build.py
```

`ui/lottie/RageLottie.kt` lists them by name for the app. If "Remove animations" is on in the phone's settings, everything holds still.

## The Helm Soldier

The soldier is cut out of hand-made 2D character sheets, 40 drawings so far. Each one is a file in `app/src/main/assets/soldiers`: its parts (helmet, arms, body, cape, wings) as small pictures, plus how every part bends over the loop. `ui/soldier/SoldierRig.kt` plays them live with plain Compose and Canvas, no game engine.

- `domain/MascotStateEngine.kt` turns your logs into scores for upper body, legs, belly and energy
- `domain/SoldierLook.kt` picks the drawing that fits those scores best, and the view bends it to match the rest
- `ui/soldier/HelmSoldierView.kt` shows him, with reactions and the back-season wings

**Try it by hand:** in Android Studio open `HelmSoldierPlaygroundScreen.kt` and use the previews, or run `PlaygroundActivity` (debug builds only). It has sliders for the body, a wings switch and a button for every reaction.

**Use your own PNG parts:** name them `soldier_head.png`, `soldier_body.png`, `soldier_belly.png`, `soldier_cape.png`, `soldier_arm_left.png`, `soldier_arm_right.png`, `soldier_leg_left.png`, `soldier_leg_right.png`, `soldier_wing_left.png` and `soldier_wing_right.png`, and put them in `app/src/main/res/drawable-nodpi/`. Turn on "PNG slots" in the playground to see them. A slot without a file shows a plain shape. Frames and joints are in `ui/soldier/SoldierParts.kt`.

No page of the app shows this soldier yet: that comes next.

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
├── domain/                Calc.kt (Epley, Mifflin-St Jeor, streaks, heatmap), Badges.kt,
│                          Load.kt (day score and color), Coach.kt, Science.kt, Splits.kt,
│                          Exercises.kt, Muscle.kt, Intensity.kt, MascotBrain.kt
├── security/              database key (DbKey.kt), fingerprint/PIN lock (AppLock.kt)
└── ui/                    theme, shared components, the Lottie library, one file per screen
```

Fonts are bundled under the SIL Open Font License (see `docs/font-licenses`): Rubik Distressed, Anton, Barlow, Barlow Condensed, JetBrains Mono. Animations play with lottie-compose (Apache 2.0).
