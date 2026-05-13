# Limb Motion Recognition & Assistant — Android App (S1 + S2 + M1)

## Overview

Android implementation of the rehabilitation training platform App side. Three modules run on the same Android device:

- **S1 (Sensor)**: BLE IMU sensor connection (Java, from S1 team)
- **S2 (Data Processing)**: Data validation, joint angle computation, async buffering (Kotlin)
- **M1 (App Frontend)**: Native Android UI for login, session control, real-time data display, V2 backend upload (Kotlin)

**Data flow**: S1 (BLE sensors) → S2 (processing) → M1 (display + upload to V2)

## Build & Run

1. Open the project in **Android Studio** (Panda 4 or newer)
2. Sync Gradle (should happen automatically)
3. Connect an Android device (minSdk 31 / Android 12+) via USB
4. Click **Run**

No command-line arguments needed. The app installs as **RehabApp**.

## Usage

### 1. Login / Register
Open the app → **Auth** tab → enter credentials → Login or Register.

### 2. Configure Sensors
Switch to **Session** tab → enter BLE MAC addresses (one per line), e.g.:
```
D2:26:08:77:94:1B
D9:BC:B5:1E:39:35
```
Click **Apply** → switch to **Real BLE** mode.

### 3. Configure Session
- **Exercise Type**: e.g. `bend_knee_10`
- **Sensor Binding Method**: Back-mount (recommended), Connector-mount, or Screen-mount
- **Sensor-Joint Mapping** (JSON):
```json
{
  "D2:26:08:77:94:1B": "left_knee",
  "D9:BC:B5:1E:39:35": "left_knee"
}
```

### 4. Run Session
Click **Start Session** → switch to **Data** tab to see real-time data:
- Summary cards (Samples / Angles / Errors)
- Joint angle cards with current values
- Line chart of angle history
- Sensor sample table, angle log, error log

Click **Stop Session** when done.

### 5. AI Recommendations
**AI** tab → **Load Recommendations** to fetch analysis from V2 backend.

## Project Structure

```
app/src/main/java/com/dsd/
├── s1/              # S1 module (Java, from S1 team, unchanged)
│   ├── ble/         # SensorService, SensorWorker, WitMotionParser, SensorState
│   ├── model/       # SensorSample, SensorConfig, SensorStatus, ServiceConfig
│   └── util/        # CsvWriter
├── s2/              # S2 module (Kotlin)
│   ├── model/       # StartResult, SessionSummary, FormatData, SessionContext, TargetAngle, ErrorEvent
│   ├── core/        # JointAngleComputer, DataAcqCore, S1 interfaces
│   ├── buffer/      # AsyncBuffer (thread-safe, per-consumer cursors)
│   ├── sim/         # SimulatedSensorService (for testing without hardware)
│   ├── S1RealModule.kt   # Adapter wrapping S1 Java SensorService
│   └── S2Module.kt       # Facade: s2.session.start/stop, s2.data.read
└── m1/              # M1 module (Kotlin)
    ├── api/         # V2ApiClient (OkHttp), PayloadConverter
    ├── ui/          # MainActivity, MainViewModel, 5 Fragments, 4 RecyclerView Adapters
    └── util/        # TimeUtil
```

## V2 Backend

- **Base URL**: `http://113.44.220.94:3000`
- **Measurement upload**: `POST /measurements/raw` (IS-negotiated S2 format)

## Interface Compliance

All cross-team interfaces strictly follow the **Total Interface Specification v1.0**. No interfaces are added, removed, or modified. See the Windows version README for full interface documentation.

## Dependencies

- OkHttp (HTTP client)
- Gson (JSON)
- MPAndroidChart (line chart)
- Kotlin Coroutines (async)
- AndroidX Lifecycle, Fragment, RecyclerView, Material
