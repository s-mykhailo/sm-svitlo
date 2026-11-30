# SM Svitlo

> **Fork:** [SM Svitlo Address](https://github.com/s-mykhailo/sm-svitlo-address) - DTEK schedules by address instead of queues.

[Українська](README.uk.md)

An Android app with DTEK Dnipro power outage schedules. Shows when the power goes off and on for your outage group, sends a reminder before it happens and has a home-screen widget.

<p>
  <img src="docs/screenshots/main.jpg" width="200">
  <img src="docs/screenshots/schedule.jpg" width="200">
  <img src="docs/screenshots/add-schedule.jpg" width="200">
  <img src="docs/screenshots/home-widget.jpg" width="200">
</p>

## Features

- Several schedules at once, each with its own name and group (home, dacha, school), including the ЦЕК groups
- Find your group by address from the DTEK database (city, street, house)
- Live outage status at your address (emergency, accident, planned) with restore time and push notifications
- Approximate group by GPS for places missing from the DTEK database (garden cooperatives, new streets): nearest DTEK address via OpenStreetMap
- Current status ("power on until 16:30") and time until the next change
- Hour grid for today and tomorrow (when DTEK publishes it), with "on", "off" and "possible" states
- Warning banner when emergency outages are in effect
- Reminders before an outage or restore: at the moment, or 5, 10, 15, 30, 60 minutes before, set per group
- Home-screen widget with a 24-hour bar: color, dark or light black-and-white style, background opacity, chosen groups
- Background updates every 15 minutes, every minute while the app is open, plus an optional real-time mode with a persistent status notification
- Themes: system, light, dark, AMOLED black, Material You colors, six accent colors, UI scale

<p>
  <img src="docs/screenshots/widget-settings.jpg" width="200">
  <img src="docs/screenshots/settings.jpg" width="200">
  <img src="docs/screenshots/settings-updates.jpg" width="200">
</p>

## Privacy

On each successful background sync the app sends an anonymous daily ping (a random install ID, no personal or device data) to a usage counter; the code is open source and inspectable.

## Data source

Schedules come from the open [outage-data-ua](https://github.com/uapowerguardkit/outage-data-ua) dataset (`data/dnipro.json`). Address lookup, address outage status and the direct schedule source use the DTEK website (dtek-dnem.com.ua) in a hidden WebView. GPS lookup uses the OpenStreetMap [Overpass API](https://overpass-api.de).

## Tech

- Kotlin, Jetpack Compose, Material 3
- WorkManager for background sync, AlarmManager for exact reminders, a foreground service for real-time mode
- minSdk 26, targetSdk 35, version 2.0.0
- Unit tests for the schedule logic and screenshot tests with Paparazzi (`app/src/test`)

## Changes

See [CHANGELOG.md](CHANGELOG.md) (Ukrainian).

## Build

1. Android SDK 35 and JDK 17.
2. Create `local.properties` with `sdk.dir=/path/to/android-sdk`.
3. To sign a release build, copy `keystore.properties.example` to `keystore.properties` and fill it in.
4. `./gradlew assembleRelease`, tests: `./gradlew test`.

## Author

S-Mykhailo - [@savchenko_mykhailo](https://t.me/savchenko_mykhailo)

## License

All Rights Reserved. The source is here to read, not to reuse — no copying, modifying, or redistributing without permission. See [LICENSE](LICENSE). Not affiliated with DTEK.

---

## Автооновлення та автор

Сервіси автооновлюються з GitHub.

- Репозиторій: https://github.com/s-mykhailo/sm-svitlo
- Канал: https://t.me/s_mykhailo_dev
- Автор: https://t.me/savchenko_mykhailo
