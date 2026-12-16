# PINKET — Android shopping list

Native Android application built with Kotlin + Jetpack Compose.

## Included
- Pink and dark themes (theme preference is saved locally).
- Shopping list: add, remove, mark purchased, search, change quantity.
- Product categories.
- Manual price comparison for Magnit and Pyaterochka.
- Basket estimate based on the lowest entered price.
- Editable shopping budget.
- Local persistence using Android DataStore.

## Important about prices
Prices are entered manually in this version. No live store prices are fetched. Real-time prices require a permitted and reliable data source from the retailers or another licensed provider, plus store-level matching (city, address, loyalty price, package size and timestamp).

## Build locally
- Android Studio with Android SDK Platform 35 and Build Tools installed.
- JDK 17.
- Gradle 8.9.

From this directory run:

```bash
gradle --no-daemon assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

## Build APK without installing Android Studio on your phone
1. Create a GitHub account and a new empty repository.
2. Upload the contents of this project (the `app`, `.github`, and Gradle files) to the repository's main branch.
3. Open the repository's **Actions** tab.
4. Select **Build PINKET APK** and press **Run workflow** (or wait for the first push build).
5. Open the completed workflow run and download the `PINKET-debug-apk` artifact.
6. Extract the downloaded ZIP on your phone and install `app-debug.apk`.

GitHub Actions uses a cloud Linux runner with Java 17 and Gradle 8.9. You do not need Android Studio on your phone or a local Android emulator.

Package: `ru.pinket.app`
Minimum Android: 8.0 (API 26)
Target SDK: 35
