# MechanAI Android

Android application for real-time OBD-II vehicle diagnostics using Bluetooth communication with an ELM327-compatible adapter.

MechanAI provides live vehicle telemetry, diagnostic trouble code (DTC) management, driving session recording, AI-assisted diagnosis, PDF report generation, and cloud synchronization through Firebase.

> This repository contains only the Android application. The ESP32 ECU emulator used during development is available in a separate repository.

---

## Features

- Bluetooth communication with ELM327-compatible devices
- Real-time OBD-II Live Data visualization
- Vehicle management
- Diagnostic Trouble Code (DTC) reading and clearing
- Driving session recording
- Historical trip analysis
- PDF report generation
- AI-assisted diagnostic support using Google Gemini
- Firebase Authentication
- Firestore cloud synchronization
- Offline cache support

---

## Tech Stack

- Kotlin
- Jetpack Compose
- MVVM Architecture
- Coroutines
- StateFlow
- Bluetooth Classic (SPP)
- Firebase Authentication
- Cloud Firestore
- Google Gemini API
- MPAndroidChart
- Android PDF Framework

---

## Architecture

The application follows the MVVM architectural pattern.

```
UI (Jetpack Compose)
        │
ViewModels
        │
Repositories
        │
────────────────────────────────────
Bluetooth Layer
Firebase
Gemini API
PDF Generator
```

Responsibilities are separated between presentation, business logic and data access layers.

---

## Main Modules

### Dashboard

Displays vehicle information and provides access to all application features.

### Live Data

Reads OBD-II PIDs in real time through Bluetooth communication with an ELM327-compatible interface.

Examples:

- Engine RPM
- Vehicle Speed
- Coolant Temperature
- Intake Air Temperature
- Fuel Level
- Engine Load
- Battery Voltage
- Throttle Position

### Diagnostics

- Read stored Diagnostic Trouble Codes (DTCs)
- Clear DTCs
- Display code descriptions

### Driving Sessions

Stores periodic snapshots of vehicle telemetry during a trip.

Recorded information includes:

- Timestamp
- Speed
- RPM
- Coolant temperature
- Fuel level
- Battery voltage
- Engine load

Sessions are synchronized with Firebase and can be reviewed later.

### Reports

Generate PDF reports containing:

- Vehicle information
- Recorded diagnostic codes
- Live sensor values
- AI diagnosis summary

### MechanAI Assistant

Conversational assistant powered by Google Gemini.

The assistant receives:

- Vehicle information
- Active DTCs
- Live sensor values
- User question

to generate contextual diagnostic assistance.

---

## Firebase

The application uses Firebase for:

- Authentication
- Cloud Firestore
- User data synchronization

Each user has isolated access to their own vehicles, sessions and reports.

---

## Requirements

- Android 8.0 (API 26) or later
- Bluetooth Classic
- Internet connection (for Firebase and Gemini features)
- ELM327-compatible Bluetooth adapter

---

## Getting Started

Clone the repository:

```bash
git clone https://github.com/<username>/MechanAI-Android.git
```

Open the project using Android Studio.

Configure your Firebase project and place the `google-services.json` file inside the `app/` directory.

Configure your Google Gemini API key according to the project configuration.

Build and run the application on an Android device with Bluetooth support.


## License

This project is released under the MIT License.