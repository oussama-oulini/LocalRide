# LocalRide

LocalRide is a ride-hailing Android app for Marrakech. It connects passengers
and drivers with a fare negotiation flow and simulated GPS tracking. The
backend is designed to run locally alongside the app and PostgreSQL.

## Features

- Passenger registration and login
- Ride requests with vehicle choice and price calculation
- Driver offers and passenger-driver price negotiation
- Simulated live ride tracking
- Ride history and profile management
- Driver-side workflows implemented across 12 activities

## Tech stack

- Java and XML layouts
- Android Studio (minimum Android SDK: 24)
- Spring Boot with Java 17
- PostgreSQL 16 and Docker Compose

## Team

- Oussama OULINI
- Safouane NAIM
- Youness BOUSWIR
- Nouamane KHARAS

## Run locally

### Prerequisites

- Docker Desktop (Windows/macOS) or Docker Engine with the Compose plugin
- Java 17 and Maven for running the API when its implementation is available
- Android Studio with the Android SDK and platform tools (`adb`)
- A USB-connected Android phone (minimum Android version: API 24)

Run Docker commands below from the project root, where `docker-compose.yml` is
located. Compose starts the PostgreSQL database; the Android app and, once
implemented, the Spring Boot API run directly on your computer.

### 1. Configure and start PostgreSQL

The database settings have working development defaults, so creating `.env` is
optional. To customize them, copy the example file:

```powershell
Copy-Item .env.example .env
```

Or, on macOS/Linux:

```sh
cp .env.example .env
```

Edit `.env` if needed. The default configuration is:

| Setting | Default | Purpose |
| --- | --- | --- |
| `POSTGRES_USER` | `localride_user` | Database username |
| `POSTGRES_PASSWORD` | `localride_pass` | Local development password (not for production) |
| `POSTGRES_DB` | `LocalRide_db` | Database name |
| `POSTGRES_PORT` | `5432` | Port exposed on your computer |

Start the database in the background:

```sh
docker compose up -d
```

Check its status and health:

```sh
docker compose ps
```

Follow the database logs when troubleshooting (press `Ctrl+C` to stop viewing
logs; this does not stop the database):

```sh
docker compose logs -f localride-db
```

The PostgreSQL server is available to programs running on your computer at
`localhost:5432` (or `localhost:<POSTGRES_PORT>` if you changed the port).
For a locally running API, use the JDBC URL
`jdbc:postgresql://localhost:5432/LocalRide_db` and the username/password above,
adjusted to match your `.env`. To open a PostgreSQL prompt inside the container:

```sh
docker compose exec localride-db psql -U localride_user -d LocalRide_db
```

Replace the username and database in that command if you changed the defaults.
The named volume ` preserves database data when the container
is stopped or recreated.

Stop the database without deleting its data:

```sh
docker compose down
```

To delete the database and all its saved data as well, run
`docker compose down -v`. This is destructive; do not use it if you need to
keep local database contents.

### 2. Start the API

The `backend/` folder currently contains only a placeholder README, so the API
cannot be started until the Spring Boot project is added. Once it is available,
start PostgreSQL as above, then run the API from the backend directory:

```sh
cd backend
mvn spring-boot:run
```

Configure the locally running API to connect to the database using
`localhost:<POSTGRES_PORT>` and the database name, username, and password from
your `.env` (or the defaults above). The app's API base URL is
`http://localhost:8080`.

### 3. Connect and run the Android app

1. On the phone, enable Developer options and USB debugging, then connect it to
   your computer by USB and accept the debugging authorization prompt.
2. Confirm that Android Debug Bridge sees the phone:

   ```sh
   adb devices
   ```

3. Forward the phone's localhost port 8080 to port 8080 on your computer:

   ```sh
   adb reverse tcp:8080 tcp:8080
   ```

   Verify the forwarding with:

   ```sh
   adb reverse --list
   ```

   With this forwarding in place, the app can use `http://localhost:8080` on
   the phone while the API listens on port 8080 on your computer.
4. Open the project in Android Studio, select the connected phone, and run the
   app. Start the database and API first.

Remove the forwarding when it is no longer needed:

```sh
adb reverse --remove tcp:8080
```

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
backend/   Spring Boot API placeholder and backend documentation
docs/      Contributor workflow and project guidance
```

## Contributing

We use Trunk-Based Development: keep `main` buildable, work in short-lived
branches, and merge small reviewed pull requests after CI passes. See
[docs/CONTRIBUTING.md](docs/CONTRIBUTING.md) for the team workflow.

## CI

[![CI](https://github.com/<user>/<repo>/actions/workflows/ci.yml/badge.svg)](https://github.com/<user>/<repo>/actions/workflows/ci.yml)
