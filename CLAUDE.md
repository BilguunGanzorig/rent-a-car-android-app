# Rent A Car Intent — project guide for Claude

Two-screen Android car-rental app (university assignment, COS30017). Kotlin, **XML layouts (no Compose)**,
Material 3, minSdk 24 / targetSdk 36. No database or network: data is in memory + saved instance state.

## Build, test, lint

```bash
./gradlew assembleDebug          # build
./gradlew testDebugUnitTest      # JVM unit tests (app/src/test)
./gradlew lintDebug              # lint; must stay at 0 errors
./gradlew installDebug           # install on a running emulator/device
```

- The Android SDK is at `~/Library/Android/sdk`. If Gradle can't find it, run with
  `ANDROID_HOME=~/Library/Android/sdk` (`local.properties` is git-ignored).
- Run build + tests + lint before saying a change is done. CI (`.github/workflows/android.yml`) runs the same on every PR.

## Architecture

```
app/src/main/java/edu/swin/rentacar/
  MainActivity.kt      browse/search/sort cars, favourites, "My Rentals"; renders ViewModel state
  DetailActivity.kt    pick 1–7 days, validate, return result (Activity Result API)
  RentalViewModel.kt   ALL main-screen state, stored in SavedStateHandle
  model/BookingRules.kt  the only place booking rules live (≤ 400 cr per booking, balance, 1–7 days)
  model/Car.kt, Rental.kt  @Parcelize data classes
  data/CarRepository.kt  fixed, read-only catalogue of 5 cars
  FavoriteAdapter.kt, RentedAdapter.kt  ListAdapter + DiffUtil
  Insets.kt            edge-to-edge system-bar padding helper
```

## Rules to keep

- **State belongs in `RentalViewModel`**, saved through `SavedStateHandle`. Never keep screen state in Activity
  fields, and never "fix" state loss with `android:configChanges` — the dark-mode toggle and rotation recreate the Activity.
- **`CarRepository.cars` is never mutated.** Available cars are derived: catalogue − rented, then search filter, then sort.
- **Booking rules only in `BookingRules`**; both screens call it. Don't duplicate the 400 / 500 / 1–7 numbers.
- After any state change in `MainActivity`, call `render()`; adapters get new lists via `submitList`.
- **All user-visible text in `res/values/strings.xml`** (use `plurals` for counts). Spelling: "Favourites" (Australian English).
- Use current APIs: Activity Result API, `IntentCompat.getParcelableExtra`, `bindingAdapterPosition`. No deprecated calls.
- Add or update a unit test in `app/src/test` for any logic change (ViewModel and BookingRules are plain-JVM testable).
- Dependencies go through `gradle/libs.versions.toml`; don't hard-code versions in `app/build.gradle.kts`.
- Photos live in `res/drawable-nodpi/`; vector icons in `res/drawable/`.

## Git

- Branch from `main`; open a PR. Don't commit Android Studio's changes under `.idea/`, `local.properties`, or any API keys.
