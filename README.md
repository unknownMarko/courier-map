# Courier Map

[![Build](https://github.com/unknownMarko/courier-map/actions/workflows/build.yml/badge.svg)](https://github.com/unknownMarko/courier-map/actions/workflows/build.yml)

Android app for courier dispatchers. It shows the couriers' day on a map, with data from a courier dispatch API.

- Sign-in; the API and map servers can be changed on the login screen.
- Home map with the couriers' last positions for a depot and a day.
- A courier's day: the GPS track, the stops in visit order and their shipments.
- Light, dark or system theme; Slovak, Czech or English, chosen in the app or by the system.

<img src="screenshots/home.png" width="270" alt="Home map"> <img src="screenshots/courier.png" width="270" alt="A courier's day">

## Technologies

Kotlin, Jetpack Compose with Material 3, Navigation Compose, ViewModel with StateFlow, Retrofit, OkHttp,
kotlinx.serialization, DataStore Preferences, MapLibre Compose with a Protomaps basemap.

## Build

Requires JDK 17+ and Android SDK 37 (Android Studio sets the SDK path; otherwise set `ANDROID_HOME`). The app runs on
Android 8.0+.

```bash
./gradlew assembleDebug
```

No API key is needed. The app starts with a demo API and map server (`https://ak7mt.markoshub.com`) and its login filled in.
`API_URL` and `MAP_URL` in `local.properties` change the defaults.

GitHub Actions builds the app on every push. The newest APK from `main` is in the
[latest release](https://github.com/unknownMarko/courier-map/releases/latest/download/courier-map.apk).
