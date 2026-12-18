# Movie Tracker (working name)

A social movie watchlist for Android — Kotlin + Jetpack Compose, MVVM, Firebase Auth/Firestore/Storage and the TMDB API.

## Download the APK (Android)

**[⬇ Download Neutral-v1.0-debug.apk](https://github.com/vi8hxl/neutral-/releases/download/v1.0/Neutral-v1.0-debug.apk)**

- On your phone, open the link in Chrome and download the APK.
- Allow "Install unknown apps" for Chrome/Files when prompted, then open the downloaded file to install.
- All releases: https://github.com/vi8hxl/neutral-/releases

> Note: Firebase (`app/google-services.json`) and `TMDB_API_KEY` are not included in the repo, so this build opens on a setup-required screen until you follow the setup steps below and rebuild.

Screens: Splash · Login · Sign up · Profile setup · Watchlist (To watch / Watched) · Search (Movies / People) · Suggestions (Received / Sent) · Profile · Followers / Following · Edit profile · Movie detail sheet · Rating sheet.

Database structure and the full V1 blueprint live in `~/.commandcode/plans/movie-tracker-blueprint.md`.

## 1. One-time setup

### TMDB API key
1. Create a free account at https://www.themoviedb.org/ and request an API key (read access token v4).
2. Add to `local.properties` (already gitignored):

```properties
TMDB_API_KEY=your_v4_read_access_token_here
```

The token becomes `BuildConfig.TMDB_ACCESS_TOKEN` at build time — it never appears in source.

### Firebase
1. Create a project at https://console.firebase.google.com/.
2. Add an Android app with package name **`com.movietracker.app`**.
3. Enable **Authentication → Email/Password**.
4. Create **Firestore Database** (production mode) and **Storage**.
5. Download `google-services.json` and drop it in `app/google-services.json`. The Gradle build applies the Google Services plugin automatically when that file exists.
6. Deploy the included rules & indexes (needs `npm i -g firebase-tools` and `firebase login`):

```bash
firebase deploy --only firestore:rules,firestore:indexes,storage
```

If the app runs without `google-services.json`, the build still compiles but Firebase calls fail at runtime with a clear "Firebase isn't configured yet" message.

## 2. Build & run

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press Run. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

Other checks:

```bash
./gradlew lint
./gradlew test
```

## 3. How to test each feature

1. **Accounts:** open app → Create account with email, password, username. Check the live availability hint. Save profile or skip. Log out from Profile → Log in again.
2. **Search + watchlist:** Watchlist → `+` → Movies tab → search a title → tap `⊕` to add or tap the row for details. Tick a movie's checkbox → it moves to Watched.
3. **Ratings:** after ticking, rate 1–5 stars (they fill one by one), add a note, Save. Open the movie from Watched to edit rating/note or view cast/description.
4. **Profile + follows:** Profile tab shows your poster grid and counts; tap a poster for your rating. Create a second account, search People for the first username, open the profile and Follow; counts update. Tap Followers/Following lists.
5. **Suggestions:** on a movie detail sheet (Search or Watchlist) scroll to "Suggest to a friend" and tap a followed user. Log in as that user → Suggestions tab shows the badge and card → Accept adds the movie to their watchlist with "Suggested by @name", Ignore dismisses it.

## 4. Theme
All colours are tokens in `app/src/main/java/com/movietracker/app/ui/theme/Color.kt`. Change the single line `val CinemaAccent = Color(0xFFE53935)` to re-skin the accent across the app (e.g. gold `0xFFF5B841`).

## 5. Security rules (summary)
See `firestore.rules` and `storage.rules`:
- Profiles are readable by signed-in users; only the owner can write bio/photo (username immutable in V1).
- Watchlist: owner reads/writes all statuses; other users can read only `status == "watched"` items (profile grids) — to-watch stays private.
- Follows: only your own follow edges can be created/deleted; edges are immutable.
- Suggestions: only sender/recipient can read; only the recipient can accept/ignore a pending suggestion.
- Storage avatars: owner-only writes, image content type, 2 MB cap.
- Every collection defaults to deny for anything not matched.

## 6. Planned for later (not built)
- Home feed (followers' recent watched activity) — write hooks exist in `WatchlistRepository.onMovieWatched` and `TmdbRepository` comment markers; doc layout leaves room for a `feed/{uid}/items` collection.
- Google Sign-In (V1.1) — auth layer is provider-agnostic.
- Per-user theme switch / accent picker.
