# 🚗 LocalRide

**LocalRide** is a real-time ride-hailing Android application built for **Marrakech** and intercity travel across Morocco. It connects **passengers** and **drivers** through an interactive fare-negotiation flow, live OpenStreetMap road routing, and **QR code ride verification**—all powered by **Firebase Authentication** and **Cloud Firestore** with zero paid map APIs.

---

## ✨ Key Features

### 🙋 Passenger Experience
- **Smart Destination Search**: Type any place and get instant, location-biased suggestions using the free **Photon** (`photon.komoot.io`) geocoding API.
- **Live GPS & Real Road Routing**: Tracks your current GPS position on an interactive **OSMDroid** map and draws the real driving route via **OSRM** (`router.project-osrm.org`), displaying the exact distance in **km**.
- **Distance-Based Pricing & Vehicle Choice**: Choose between **🏍️ Moto** (`2.5 MAD/km`), **🚗 Standard Car** (`4.5 MAD/km`), and **🚙 Comfort Car** (`6.5 MAD/km`), adjust your offer with `-` / `+`, and automatically restrict **Moto** on intercity trips (`> 30 km`).
- **Live Driver Offers**: Watch incoming driver offers appear in real time and accept or decline them.
- **Live Driver Tracking & QR Verification**: Follow the driver's Moto/Car icon approaching your pickup along the real road route, cancel with confirmation if needed, and scan the driver's **QR code** upon arrival to verify you have the right driver.

### 🚖 Driver Experience
- **Online / Offline Mode**: Toggle availability from the top bar and view nearby `SEARCHING` ride requests in real time.
- **Smart Filtering**: Automatically filters requests by the driver's **Vehicle Type** (`Car` vs `Moto`) and **City** so drivers only see relevant rides.
- **Fare Negotiation**: Review the passenger's route and distance, adjust your counter-offer (`-` / `+` MAD), and wait for the passenger's acceptance.
- **Pickup Navigation & QR Code**: Follow the route to the passenger, display a unique scannable **QR code** (`LOCALRIDE:<rideId>:<price>`), receive instant confirmation once the passenger scans it, and mark the ride as **Completed**.

### 👤 Shared Features
- **RBAC Authentication**: Single login screen that routes users automatically to `HomeActivity` (`ROLE_PASSENGER`) or `DriverHomeActivity` (`ROLE_DRIVER`) based on their Firestore role.
- **Editable Profile**: Update your name, phone, city, country, and (for drivers) vehicle type (`Car` / `Moto`) directly in Firestore.
- **Per-User Ride History**: View your own past and active rides in clean, color-coded cards.

---

## 🛠️ Tech Stack

| Layer | Technology |
| --- | --- |
| **Mobile** | Android (Java, XML, Material 3 — Orange & Teal theme, minSdk 24) |
| **Maps & Routing** | **OSMDroid** (`6.1.18`), **Photon** (autocomplete), **OSRM** (driving routes) |
| **QR Code** | **ZXing Android Embedded** (`4.3.0`) |
| **Backend & Auth** | **Firebase Authentication** (Email/Password) & **Cloud Firestore** |

---

## 🚀 Setup & Run Locally

1. **Clone the repository** and open the `LocalRide` folder in **Android Studio**.
2. **Configure Firebase**:
   - Create a project in [Firebase Console](https://console.firebase.google.com/) and register an Android app with package name `ma.emsi.localride`.
   - Download `google-services.json` and place it in `app/google-services.json`.
   - Enable **Email/Password** under **Authentication → Sign-in method**.
   - Create a **Cloud Firestore** database (start in test mode for development).
3. **Sync & Run**:
   - Click **Sync Now** in Android Studio, connect your Android phone (with USB Debugging enabled) or start an emulator, and click **Run**.

---

## 📱 Testing the Full Flow (Two Phones or Phone + Emulator)

1. Install the app on **Phone 1** and **Phone 2** (same APK).
2. On **Phone 1**, register as **Passenger**; on **Phone 2**, register as **Driver** (choose `Car` or `Moto` and your city).
3. **Phone 1** searches a destination → **Request Ride** → **Find Drivers**.
4. **Phone 2** sees the request → **View & Send Offer** → **Send Offer**.
5. **Phone 1** taps **Accept** → live tracking starts.
6. **Phone 2** taps **Show QR Code to Passenger**, and **Phone 1** scans it with **Scan QR Code**!

---

## 👥 Team (Groupe 12 – EMSI, 4ᵉ année IIR)

- **Oussama OULINI**
- **Safouane NAIM**
- **Youness BOUSWIR**
- **Nouamane KHARAS**
