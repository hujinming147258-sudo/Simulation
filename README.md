<div align="center">

<img src="docs/assets/app_icon.svg" width="76" height="76" alt="Simulation App Icon" />

# Simulation · LiquidGeo

**4D Kinematic Location & Multi-Constellation GNSS Telemetry Simulator for Android**

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-2563EB?style=flat-square&logo=android&logoColor=white)](https://github.com/hujinming147258-sudo/Simulation/releases/tag/v1.0.0)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Liquid%20Glass-38BDF8?style=flat-square)](https://github.com/Kyant0/AndroidLiquidGlass)
[![Datums](https://img.shields.io/badge/Datums-WGS--84%20%7C%20GCJ--02%20%7C%20BD--09-1D4ED8?style=flat-square)](#gnss-telemetry--tri-datum-pipeline)
[![License: MIT](https://img.shields.io/badge/License-MIT-64748B?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v1.0.0%20APK-0F172A?style=flat-square)](https://github.com/hujinming147258-sudo/Simulation/releases/tag/v1.0.0)

<br/>

<img src="docs/assets/hero_banner.svg" width="100%" alt="Simulation LiquidGeo Hero Banner" />

</div>

---

## 4D Kinematic Motion & Drift Curves

[`KinematicEngine`](app/src/main/java/com/liquidgeo/app/engine/KinematicEngine.kt) synthesizes continuous organic trajectories (`1–10 Hz`) instead of static coordinate jumps — combining **Ornstein-Uhlenbeck mean-reverting micro-drift** (`θ = 0.55`) with route ease-in/out velocity curves and cornering deceleration:

<div align="center">
  <img src="docs/assets/kinematic_telemetry.svg" width="100%" alt="4D OU Micro-Drift Trajectory & Route Cruise Velocity Curve" />
</div>

| Mode | Behavior | Trigger & Controls |
| :--- | :--- | :--- |
| **Static Anchor** | Pinpoint dwell with smooth bounded OU micro-wander | One-tap map pin or coordinate paste |
| **Route Cruise** | Multi-waypoint path with cornering slowdown (`Once` / `Ping-Pong` / `Loop`) | GPX / KML import & export inside Settings |
| **Floating Joystick** | 360° system overlay stick with dynamic heading slewing | Overlay auto-launches when starting Joystick mode |

---

## GNSS Telemetry & Tri-Datum Pipeline

[`GnssTelemetrySimulator`](app/src/main/java/com/liquidgeo/app/engine/GnssTelemetrySimulator.kt) and [`CoordConverter`](app/src/main/java/com/liquidgeo/app/engine/CoordConverter.kt) pair multi-constellation skyplot ephemeris with bidirectional coordinate transformation and checksum-verified NMEA frames:

<div align="center">
  <img src="docs/assets/gnss_ui_showcase.svg" width="100%" alt="Multi-Constellation GNSS Skyplot & Liquid Glass Dock" />
</div>

- **Simultaneous Provider Injection**: Updates `GPS_PROVIDER`, `NETWORK_PROVIDER`, and Android 12+ `FUSED_PROVIDER` via standard Android Mock Location APIs.
- **UI Craft & Trilingual Dock**: Aligned 3-tab frosted Liquid Glass Dock (`Map · Saved · Settings`) with **Light & Dark** themes and instant switching across **简体中文**, **繁體中文**, and **English**.
- **Pin-to-Search Separation**: Dedicated device GPS recenter button returns to real hardware coordinates without confusing selected map pins.

---

## Requirements, Download & Build

- **Device Setup**: Android 8.0+ (`API 26+`) → Enable **Developer Options → Select mock location app → Simulation**.
- **Prebuilt APK**: Download [`Simulation_v1.0.0.apk`](https://github.com/hujinming147258-sudo/Simulation/releases/tag/v1.0.0) from GitHub Releases.

<details>
<summary>NMEA-0183 Sentences & Build Commands</summary>

Generated checksum-verified frames: `$GPGGA` · `$GPRMC` · `$GPVTG` · `$GPGSA` across `GPS`, `BDS`, `GLONASS`, and `Galileo` SVID ranges.

```bash
git clone https://github.com/hujinming147258-sudo/Simulation.git
cd Simulation
gradle testDebugUnitTest assembleRelease
```

</details>
