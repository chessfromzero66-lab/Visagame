# SicaGames

SicaGames is a games app, separate from the Sica assistant app. It is a native Java Android app containing Sica Chess, Pass the Bomb,
and Secret Word. The project uses Android Gradle Plugin 8.5.2, Gradle 8.7,
Java 17, minSdk 24, and targetSdk 34. It has no third-party chess library.

## Get the debug APK on a phone

1. Open the repository's **Actions** tab and choose **Android build**.
2. Select **Run workflow** (pushes to `main` also start a build).
3. When the run finishes, open it and download `sicagames-debug-apk`.
4. Open the APK on the Android phone and approve installing apps from that
   source if Android asks.

The workflow runs the local unit tests, builds the debug APK, and keeps the
artifact for three days.

## Keep APK updates installable

GitHub Actions secrets are used for a stable signing key; the keystore is not
stored in the repository. Add these repository secrets in **Settings →
Secrets and variables → Actions**:

- `SICA_DEBUG_KEYSTORE_BASE64`
- `SICA_DEBUG_STORE_PASSWORD`
- `SICA_DEBUG_KEY_ALIAS`
- `SICA_DEBUG_KEY_PASSWORD`

Use the same keystore and alias for every build. If the secrets are not set,
GitHub Actions uses Android's default debug signing key, which may change
between hosted runners and can prevent an update from installing over an older
APK.

## Current build

Five pass-and-play party games are included: Werewolf, Spy Hunt,
Undercover / Mr. White, Hidden Faker and Impostor, with shared names and points. Every game shows How to Play first.

More games: Forbidden Words, Quiz Battle, Word Chain, Pallanguzhi, Snakes
and Ladders, and Dots and Boxes.

You can play against the computer in Pass the Bomb, Quiz Battle, Word Chain,
Pallanguzhi, Snakes and Ladders, Dots and Boxes, Secret Word and chess.

History games: Who Am I?, Timeline Race, History Quiz Battle and Map Hunt.

Chess also has Secret Queen, two-phone play, online play with an online
leaderboard (needs the Firebase setup and the rules in
`app/src/main/assets/online-rules.json`), and puzzles.

The current offline build includes Pass the Bomb and Sica Chess. Chess includes
legal move generation, a search-based computer opponent, on-device two-player
play, a coach screen, game review, short lessons, a tested mate-in-one and
mate-in-two puzzle set, and a local K=32 Elo leaderboard. Pass the Bomb has
Easy/Hard topics, a hidden random 1–300 second fuse, generated sound, mute,
vibration, named players, voice announcements, and replay. Secret Word includes
pass-and-play and computer players, private word reveal, call-outs, a timer,
manual counts, speech recognition when the phone supports it, and saved games.

## Set up Firebase for Chess Online

1. A parent creates a Firebase project and a Realtime Database.
2. In Firebase Authentication, enable **Anonymous** sign-in.
3. In the app, tap **Chess Online · Server setup**.
4. Enter the Realtime Database URL (for example
   `https://your-project-default-rtdb.firebaseio.com`) and the Firebase Web API
   key from Project settings → General → Web API key.
5. Tap **Save & test**. The app tests anonymous sign-in and a database read.
   The database rules must permit the authenticated read for the test to pass.

The app's Firebase screen saves the URL and web API key on the phone and tests
anonymous sign-in and database access. Do not put an Admin SDK credential or service-account key
in the app.

## Secret Word microphone

The app asks for microphone permission only after a player turns the mic on.
It prefers Android's on-device speech recognizer when the phone supports it.
Otherwise the phone's configured speech service may process speech online.
Use the manual count buttons if recognition is unavailable or not wanted.
