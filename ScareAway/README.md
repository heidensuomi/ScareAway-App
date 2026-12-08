# Scare Away! — personal safety app for Android

Your safety. One tap away.

Two huge buttons: **SOMEONE IS FOLLOWING ME** (strobing flashlight + loud siren until you press STOP)
and **CALL HELP** (same, plus the phone dialer opens with 911 filled in — *you* press call).

Kotlin · Jetpack Compose · Material 3 · MVVM · Coroutines · min Android 12 (API 31) · target API 35 (runs on Android 16).

> **Status:** the source was written without access to an Android SDK, so it has not been compiled or run
> on a device yet. Expect to spend a few minutes on first-build fixes (e.g. a dependency version Android Studio
> wants to bump). Please test on a real phone before relying on it — see "Test checklist" below.

---

## 1. Build a debug APK

### Option A — Android Studio (recommended)
1. Install Android Studio (Ladybug 2024.2 or newer) with JDK 17 (bundled).
2. **File > Open** and pick this folder. Accept the Gradle sync (it downloads Gradle 8.9 and the SDK 35 platform).
3. **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. APK: `app/build/outputs/apk/debug/app-debug.apk`

### Option B — command line
```
gradle wrapper --gradle-version 8.9      # one time; needs Gradle installed
./gradlew assembleDebug
```

### Option C — no computer setup: GitHub Actions
Push this folder to a GitHub repo, open **Actions > Build APK > Run workflow**, then download the
`scare-away-debug-apk` artifact. (`.github/workflows/build-apk.yml` is included.)

### Install on the phone
Copy the APK to the phone and open it (allow "install unknown apps" for your file manager), or:
`adb install -r app/build/outputs/apk/debug/app-debug.apk`

## 2. Build a signed release APK

1. Create a keystore (keep it and its passwords safe — you need the same one for every update):
   ```
   keytool -genkeypair -v -keystore scareaway-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias scareaway
   ```
2. Create `keystore.properties` in the project root (it is git-ignored):
   ```
   storeFile=scareaway-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=scareaway
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. `./gradlew assembleRelease` (or Android Studio: **Build > Generate Signed App Bundle / APK > APK**).
4. APK: `app/build/outputs/apk/release/app-release.apk` (minified + resource-shrunk).
   Without `keystore.properties` the release build is *unsigned* and will not install.

---

## How it works

| Piece | File | Job |
|---|---|---|
| Session state | `domain/EmergencyState.kt` | Single source of truth: mode, flashlight/alarm/dialer status |
| Service | `service/EmergencyService.kt` | Owns torch, siren, audio focus, wake lock. One start path, one stop path |
| Torch | `hardware/FlashlightController.kt` | `CameraManager.setTorchMode()`, failures reported not thrown |
| Siren | `hardware/AlarmPlayer.kt`, `SirenSynth.kt` | Synthesised wail, gapless loop on the ALARM stream, max volume, restored on stop |
| ViewModel | `ui/MainViewModel.kt` | Debounce, optional confirmation, starts/stops the service, dialer events |
| UI | `ui/screens/*`, `ui/components/*` | Home, Emergency-active screen, settings & confirm dialogs |

### Safety behaviour
- **STOP is always reachable**: pinned big button on the emergency screen, plus a STOP action in the
  ongoing notification (works from the lock screen). Back/Home/swiping the app away do **not** stop the alarm.
- **No stuck alarms**: `releaseResources()` is idempotent and also runs in `onDestroy()`; the service is
  `START_NOT_STICKY`, so a killed process never restarts into a running siren.
- **Never silently calls**: uses `ACTION_DIAL` (no `CALL_PHONE` permission). The screen says
  "DIALER OPENED - CALL NOT CONFIRMED" because the app cannot know whether you pressed call.
  It never redials.
- **Phone calls**: when a call starts (including your emergency call) the siren pauses so you can be heard,
  and resumes automatically when the call ends. The flashlight keeps going.
- **Overheating**: at "severe" thermal status the strobe pauses (siren continues) and resumes when the phone cools.
- **No flashlight / flashlight busy**: the app installs and works alarm-only; if another app holds the torch it keeps retrying.
- **Double taps**: ignored for ~1.2 s and while a session is active.
- **Rotation**: ViewModel + service state survive; layouts adapt to landscape.

### Settings (gear icon, top right)
Confirm-before-activating (off by default) · flashlight blink speed (Max 60 ms / Fast 100 ms / Normal 200 ms) ·
emergency number (911 / 112 / 999 / 000).

### Permissions
| Permission | Why |
|---|---|
| `VIBRATE` | confirmation buzz |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | keep siren + strobe alive in the background |
| `WAKE_LOCK` | keep strobing with the screen off (released on stop, 4 h hard cap) |
| `POST_NOTIFICATIONS` (Android 13+, runtime) | show the STOP notification; app still works if denied |

`CAMERA` is deliberately **not** requested: `setTorchMode()` does not need it. No location, contacts,
microphone, phone or storage permissions.

## Test checklist (on a real device)
1. Tap **SOMEONE IS FOLLOWING ME**: torch strobes, siren loud, emergency screen shows both as active; STOP ends both.
2. Tap **CALL HELP**: dialer opens with 911 typed in, nothing is dialled; return to the app: emergency screen still active.
3. Press call in the dialer (use a test number via Settings if you do not want to reach 911): siren pauses during the call and resumes after.
4. Lock the screen / press Home: siren and strobe continue; STOP from the notification works.
5. Swipe the app from recents: siren continues; STOP from the notification.
6. Rotate the phone during an emergency. Turn on "Confirm before activating" and check the dialog.
7. Do-Not-Disturb: the siren uses the alarm stream, which DND normally allows; check your phone's "Alarms" exception.

## Known limits
- Some phones cannot toggle the torch faster than ~100 ms; "Max" may look like "Fast" there.
- The app raises the alarm-stream volume to maximum and restores your previous level on stop. If the process
  is killed mid-session the volume stays high until you lower it.
- This app is a deterrent and attention-getter. It is not a substitute for calling emergency services.
