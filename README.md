# Courier Map

Android app for dispatchers of a courier company. It shows the couriers' day on a map, with data from
a courier dispatch API.

- Sign in; the API server can be changed on the login screen.
- Home map: the couriers' last positions for a depot and a day, with a pull-up list of couriers.
- A courier's day: the GPS track, the stops in visit order with their results, and each stop's shipments.
- Light, dark or system theme; Slovak, Czech and English.

<img src="screenshots/home.png" width="270" alt="Home map"> <img src="screenshots/courier.png" width="270" alt="A courier's day">

## Technologies

- Kotlin, Jetpack Compose with Material 3, Navigation Compose
- ViewModel with StateFlow; screens get data only through ViewModels and repositories
- Retrofit, OkHttp and kotlinx.serialization for the REST API (GET and POST, session cookie)
- DataStore Preferences for the session, the chosen depot, server and theme
- MapLibre Compose with a Protomaps basemap (PMTiles)

## Build

Requirements: Android Studio with JDK 17 or newer and Android SDK platform 37. The app runs on Android 8.0
(API 26) and newer.

The app needs two addresses, set in `local.properties` in the project root (or as environment variables):

```properties
API_URL=https://your-api-server.example
MAP_URL=https://your-map-server.example
```

- `API_URL` is the API server the app signs in to. Without it, enter the server on the login screen.
- `MAP_URL` serves the basemap, fonts and icons. Without it, the map shows only the couriers and routes.

There is no API key: signing in needs an account with access to the map module.

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`, or run the app from Android Studio.
