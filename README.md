# Quiet TV Home

Press Home and go straight to the apps you picked. Quiet TV Home is an ad-free Google TV launcher with individual profiles and an optional watchlist for returning shows.

[Build and install](#set-it-up) · [Switch back](#go-back-to-googles-home-screen) · [Privacy](#privacy) · [Report device compatibility](https://github.com/welcomematt78-code/quiet-tv-home/issues/new?template=feedback.yml)

**Source build required.** The project uses Kotlin and Jetpack Compose. You can try the launcher without a TMDB token. Keep your configured APK private if you add a token.

## What’s on the screen

- **Only your apps.** Up to eight tiles, in your order. No ads, no sponsored rows.
- **A screen per person.** It follows the account picked on Google TV's own "Choose an account" screen. Two themes are included, plus a shared screen for everyone else.
- **New shows on the tiles (optional).** Each service's tile rotates through artwork from its new series and seasons of the last 21 days. If a service has nothing new, its tile shows what's popular there, labeled "Popular".
- **"Waiting for" list.** Hold a tile to mark its show. When a new season arrives, it goes to the front.
- **Weather, clock, Wi-Fi, settings and smart home.** The smart home button opens Google TV's own panel.
- **The Home button comes here** instead of Google's home screen, using an accessibility service you turn on.

Built for and used on the Google TV Streamer (4K). Other Google TV devices on Android 12 or later may work, but haven't been tested. The Home button, profiles and smart home button depend on Google's launcher (`com.google.android.apps.tv.launcherx`), so a Google update could break them.

## Help test other TVs

[Share a device report](https://github.com/welcomematt78-code/quiet-tv-home/issues/new?template=feedback.yml) with your model, Android version and whether Home and account switching worked. A successful test is useful too. Leave out account names, tokens and photos of your profile screen.

## Set it up

You need a computer with JDK 17, the Android SDK (Android Studio includes both) and `adb`.

### 1. Make it yours

Edit [`Config.kt`](app/src/main/java/app/quiettvhome/Config.kt):

| Setting | What it does |
|---|---|
| `HOUSEHOLD_NAME`, `HOUSEHOLD_NOTE` | The name at the top left, and optional small text after it |
| `PEOPLE` | First names as they appear on your TV's account screen, each with a tagline and theme |
| `APPS` | Which apps appear, in what order |
| `WEATHER`, `FAHRENHEIT` | Your city's coordinates and units, or `null` for no weather |
| `REGION`, `SHOW_LANGUAGE` | Country and language for new shows |

Until you change `PEOPLE`, you'll see the shared screen, which has no show artwork.

To add an app that isn't in the list, find its package name with `adb shell pm list packages -3`. Then add it to `APPS` **and** to `<queries>` in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).

Colors live in [`Brand.kt`](app/src/main/java/app/quiettvhome/Brand.kt) and [`Themes.kt`](app/src/main/java/app/quiettvhome/ui/Themes.kt). The app's name is in [`strings.xml`](app/src/main/res/values/strings.xml).

### 2. Add a TMDB token (optional, for show artwork)

Create a free account at [themoviedb.org](https://www.themoviedb.org), then copy the **API Read Access Token** from Settings → API. Put it in a file called `local.properties` in this folder:

```properties
tmdb.token=YOUR_TOKEN
```

Git ignores that file. The token does end up inside the APK you build, so don't share that APK.

Service IDs can differ by country. If you change `REGION`, check the `providerIds` in `Config.kt` against [TMDB's provider list](https://developer.themoviedb.org/reference/watch-providers-tv-list).

### 3. Build it

Open the folder in Android Studio once so it finds your Android SDK, or set `ANDROID_HOME`. Then run:

```bash
./gradlew testReleaseUnitTest assembleRelease
```

### 4. Install it

On the TV, open Settings → System → About and select the build number seven times to unlock Developer options. Then open Settings → System → Developer options → Wireless debugging and turn it on. Choose the option to pair with a code, and use the addresses the TV shows (the pairing port and the connection port are different):

```bash
adb pair TV_ADDRESS:PAIRING_PORT
```

```bash
adb connect TV_ADDRESS:PORT
```

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### 5. Turn on the Home button

On the TV, open Settings → System → Accessibility, select **Quiet TV Home button** and turn it on. Press Home.

If it isn't listed there, you can turn it on from the computer. The first command shows any accessibility services already on. The second **replaces** that list, so if the first one shows any, add them to it, separated by colons.

```bash
adb shell settings get secure enabled_accessibility_services
```

```bash
adb shell settings put secure enabled_accessibility_services app.quiettvhome/app.quiettvhome.HomeButtonService
```

```bash
adb shell settings put secure accessibility_enabled 1
```

## Go back to Google's home screen

Turn off **Quiet TV Home button** in Settings → System → Accessibility, or remove the app:

```bash
adb uninstall app.quiettvhome
```

Google's home screen is never removed or changed.

## Privacy

There are no ads, analytics or accounts, and the app has no server of its own.

- **Weather:** [Open-Meteo](https://open-meteo.com) gets the coordinates in `Config.kt`.
- **Shows:** TMDB gets your token, your list of services, region, language, dates and show IDs. The show IDs include "Waiting for" shows, but not whose list they're on.
- As with any internet request, both services can see your IP address.
- **Accessibility service:** it is limited to Google's launcher. On the account screen it reads the labels, which include names and email addresses, in memory to see which profile is active. It stores only the matching first name from your `Config.kt`. It never logs or sends any of it.
- "Waiting for" lists stay on the TV.

If you publish your own copy, remember that `Config.kt` will hold your family's names and town.

## Good to know

- YouTube has its own "Who's watching?" list and doesn't follow the Google TV account.
- YouTube has no feed of new shows, so its tile gets a drawn picture. Movies Anywhere shows movies newly released to buy digitally, not the ones you own.
- Two people with the same first name can't have separate screens.

## Credits

This product uses the TMDB API but is not endorsed or certified by TMDB. Streaming availability data is from JustWatch, through TMDB. Weather data is from Open-Meteo (CC BY 4.0).

Josefin Sans and Inter are used under the SIL Open Font License; see [`FONT-LICENSES-OFL.txt`](FONT-LICENSES-OFL.txt). Everything else is under the [MIT License](LICENSE).

This is a personal project, not affiliated with Google or any streaming service. Their names are trademarks of their owners.

## Related project

[Helm](https://github.com/welcomematt78-code/helm) is an Android phone launcher with live aircraft radar and daylight-responsive wallpapers.
