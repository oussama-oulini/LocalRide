# LocalRide

LocalRide is a ride-hailing Android app for Marrakech. It connects passengers
and drivers with a fare negotiation flow and real-time GPS tracking. The
backend relies on Firebase: there is no server to host.

> **Status:** the 12 screens and their navigation are in place and currently run
> on mock data. The Firebase and map integration is in progress.

## Features

- Registration and login for passengers and drivers
- Ride requests with vehicle choice and price calculation
- Price adjustment between 70% and 150% of the reference price
- Driver offers, accepted or refused by the passenger
- Live ride tracking and vehicle check by QR code
- Ride history, ratings and profile management

The app has 12 activities in total. `LoginActivity` is the launcher activity.

## Tech stack

- Java and XML layouts
- Android Studio (minimum Android SDK: 24)
- Firebase Authentication and Cloud Firestore (free Spark plan, without Cloud
  Functions or Cloud Storage)
- OpenStreetMap with osmdroid for the map (free, no API key)
- Android `LocationManager` for the driver's GPS position
- ZXing for the QR code

## Team

- Oussama OULINI
- Safouane NAIM
- Youness BOUSWIR
- Nouamane KHARAS

## Run locally

### Prerequisites

- Android Studio with the Android SDK
- An Android phone or emulator (minimum Android version: API 24)

### Configure Firebase

`google-services.json` is not in Git. Ask Safouane for it and place it at
`app/google-services.json`. The project compiles without it (as in CI), but
Firebase features then fail at runtime.

The Firestore security rules are in `firestore.rules`. After a change, publish
them in the Firebase console (Firestore > Rules).

### Run the app

1. On the phone, enable Developer options and USB debugging, then connect it to
   your computer by USB and accept the debugging authorization prompt.
2. Open the project in Android Studio, select the device, and run the app.

Never commit an API key or any other secret.

## Generate a debug APK

From the project root, run:

```sh
./gradlew assembleDebug
```

On Windows, run `gradlew.bat assembleDebug`. The APK is generated at
`app/build/outputs/apk/debug/app-debug.apk`.

## Project structure

```text
app/       Android application (Java and XML)
docs/      Contributor workflow and project guidance
```

## Contributing

We use Trunk-Based Development: keep `main` buildable, work in short-lived
branches, and merge small reviewed pull requests after CI passes. See
[docs/CONTRIBUTING.md](docs/CONTRIBUTING.md) for the team workflow.

## CI

[![CI](https://github.com/oussama-oulini/LocalRide/actions/workflows/ci.yml/badge.svg)](https://github.com/oussama-oulini/LocalRide/actions/workflows/ci.yml)
