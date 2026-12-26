# RAGE · Self Tracker

A private, offline fitness tracker for Android, written in Kotlin with Jetpack Compose.

Your training log works like a game: a Helm Soldier trains with you, every set earns XP, and only real work marks the day.

<p><img src="docs/screenshots/setup.png" width="150" alt="First setup"> <img src="docs/screenshots/result.png" width="150" alt="Your calories"> <img src="docs/screenshots/home.png" width="150" alt="Home"> <img src="docs/screenshots/train.png" width="150" alt="Train"> <img src="docs/screenshots/log.png" width="150" alt="Log a set"> <img src="docs/screenshots/food.png" width="150" alt="Food"> <img src="docs/screenshots/saved.png" width="150" alt="Set saved"> <img src="docs/screenshots/progress.png" width="150" alt="Progress"> <img src="docs/screenshots/options.png" width="150" alt="Options menu"> <img src="docs/screenshots/splits.png" width="150" alt="Splits"> <img src="docs/screenshots/ladders.png" width="150" alt="Calisthenics steps"> <img src="docs/screenshots/muscles.png" width="150" alt="Muscles"></p>
<sub>Screens show made-up sample data.</sub>

- **First open**: a few easy questions, one per page: gender, age, height, weight (metric or US units), activity, goal, where you train and your character. At the end it shows what you burn (TDEE), how much to eat and a first training plan
- **Home**: your streak, your level, calories eaten against what you burn (TDEE), today's contributions, and one button for what comes next
- **Train**: today's list from the split you follow, with sets and reps for every exercise. Days without sets, like cardio, take one tap
- **Log a set**: start at the target, take off the reps you missed, save. Then a 90 second rest timer and the next set
- **Progress**: a calendar colored from light yellow to deep red, how often you train each part, a chart per lift (estimated 1RM, Epley: `w × (1 + reps/30)`) and the full history
- **Tools**: Food (Mifflin-St Jeor × activity level ± goal), the Library (18 splits, 4 of them without a gym, 26 muscles, what colors a day, and the studies) and Body
- **⋮ menu**, on every tab: your level and how much it asks of a day, a bad day, another day of your split, a run or class, a missed set, medals, your details and the tour

## The calorie target

`domain/Calc.kt` uses Mifflin-St Jeor × activity level. "Lose fat" takes off 500 kcal and "Build muscle" adds 300. It never aims below 1,500 kcal for men or 1,200 for women, the [usual limit without a health professional](https://www.health.harvard.edu/staying-healthy/calorie-counting-made-easy), and never asks you to eat more than you burn to lose fat. Losing fat isn't offered under 18 or when your weight is already low for your height (BMI under 18.5). It is an estimate, not medical advice.

## The rules of the log

- **No work, no mark.** Opening the app does nothing. Your first set starts the day.
- **Contributions count themselves.** One set is one, a run or class is one for every 5 minutes. A full day is 10 plus your level, at most 20, and that decides the color. Nobody rates a workout by hand.
- **RIR fills itself in.** Target 10 and you stopped at 8: 2 reps in reserve. Reach the target and it asks, because only you know. "Hit failure" makes it 0, and stopping short of the target is never a reason for the coach to add weight.
- **Forgot to finish?** After 90 minutes without a set, the day closes itself at your last set.
- **Rest doesn't break the streak.** Planned rest days of your split get a shield, and so does one bad day a week. A shield adds nothing, it only keeps the streak alive.
- **XP**: 10 a set, 2 a minute for runs and classes, at most 150 a day so more and more is never the way to win. Resting never takes any away.

Sets, reps, the rest timer and the XP numbers are this app's own simple picks, not a study's.

## Home workouts and calisthenics

Bodyweight training has no plates to add, so `domain/Ladders.kt` moves you to a harder version instead. There are 10 ladders, for example wall push-ups up to one-arm push-ups. Reach the target in 3 sets on one day and the next step replaces it in your list. If your best set is under 3 reps, it goes one step back. Where you stand is worked out from the log.

Calisthenics has three levels: beginner, strength and hypertrophy. Home Workout climbs the same ladders without a pull-up bar.

## How the coach works

`domain/Load.kt` scores a day as effort × minutes. Effort comes from the session's intensity or from each set's RIR. The coach compares that score with your middle training day of the last 4 weeks. The calendar doesn't use it: its colors come from `domain/Contributions.kt`.

`domain/Coach.kt` turns the log into one piece of advice a day, with the numbers that set it off and the study behind it. It never forbids training, predicts injuries or diagnoses anything. The cutoffs are this app's own picks. The studies and their limits are in `domain/Science.kt` and inside the app. It is training advice, not medical advice.

## The Rage Lottie library

Every moving icon in the app is an original [Lottie](https://airbnb.io/lottie/) file in `app/src/main/res/raw`:

- `icon_*`: 38 icons, 18 of them for training splits, that move once when you tap them

They are drawn by small Python scripts with no dependencies, so you can add an icon in code:

```bash
python3 tools/lottie/build.py
```

`ui/lottie/RageLottie.kt` lists them by name for the app. If "Remove animations" is on in the phone's settings, everything holds still.

## The muscle map

`app/src/main/assets/muscles` holds a front and a back body, cut out of hand-made anatomy sheets, and a numbered map that says which pixel belongs to which muscle. `ui/components/BodyMap.kt` paints any set of muscles red on them, so two pictures cover every split and all 26 targets.

## The Helm Soldier

The soldier is cut out of hand-made 2D character sheets, 40 drawings of himself and 112 of exercises. Each one is a file in `app/src/main/assets/soldiers`: its parts (helmet, arms, body, cape, wings) as small pictures, plus how every part bends over the loop. `ui/soldier/SoldierRig.kt` plays them live with plain Compose and Canvas, no game engine.

- `domain/MascotStateEngine.kt` turns your logs into scores for upper body, legs, belly and energy
- `domain/SoldierLook.kt` picks the drawing that fits those scores best, and the view bends it to match the rest
- `ui/soldier/HelmSoldierView.kt` shows him, with reactions and the back-season wings

**Try it by hand:** in Android Studio open `HelmSoldierPlaygroundScreen.kt` and use the previews, or run `PlaygroundActivity` (debug builds only). It has sliders for the body, a wings switch and a button for every reaction.

**Use your own PNG parts:** name them `soldier_head.png`, `soldier_body.png`, `soldier_belly.png`, `soldier_cape.png`, `soldier_arm_left.png`, `soldier_arm_right.png`, `soldier_leg_left.png`, `soldier_leg_right.png`, `soldier_wing_left.png` and `soldier_wing_right.png`, and put them in `app/src/main/res/drawable-nodpi/`. Turn on "PNG slots" in the playground to see them. A slot without a file shows a plain shape. Frames and joints are in `ui/soldier/SoldierParts.kt`.

**While you log a set** he does that exercise. There are 112 hand-made exercise drawings, one for every exercise in the library plus an outdoor run and sprints for run days. Each is cut into parts and moves the way the exercise does (`ExerciseDrawings`, files 101.rig to 212.rig). An exercise you made up yourself shows him standing.

**Where he stands:** always on the ground, never over text, and not on Tools or Progress, where the numbers need the room. On Home he shows your own body, or what kind of day it is.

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
├── domain/                Training.kt (the daily list, targets, auto-RIR), Streak.kt, Xp.kt,
│                          Calc.kt (Epley, Mifflin-St Jeor, heatmap), Badges.kt,
│                          Load.kt (day score and color), Coach.kt, Science.kt, Splits.kt,
│                          Exercises.kt, Muscle.kt, Intensity.kt, MascotBrain.kt
├── security/              database key (DbKey.kt), fingerprint/PIN lock (AppLock.kt)
└── ui/                    theme, shared components, the Lottie library, one file per screen
```

Fonts are bundled under the SIL Open Font License (see `docs/font-licenses`): Rubik Distressed, Anton, Barlow, Barlow Condensed, JetBrains Mono. Animations play with lottie-compose (Apache 2.0).
