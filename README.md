# Simulation

An Android high-fidelity 4D location & GNSS telemetry simulation app built with Jetpack Compose and real-time Liquid Glass (`io.github.kyant0:backdrop`) rendering.

## Features

- **Liquid Glass UI**: Real-time optical refraction across the top bar, floating HUD controls, and 3-tab dock (`Map`, `Saved`, `Settings`) over a native Compose slippy tile map.
- **Multi-Language Support**: Instant switching between **简体中文**, **繁體中文**, and **English**, with clean Light & Dark modes.
- **4D Kinematic Engine**:
  - Ornstein-Uhlenbeck (OU) mean-reverting micro-drift
  - Multi-waypoint route interpolation with cornering deceleration and ease-in/ease-out speed curves
  - Terrain elevation synthesis and configurable 1–10 Hz frame injection
- **Three Simulation Modes**:
  - **Static Anchor**: Pinpoint dwell with realistic organic GPS micro-wander
  - **Route Cruise**: Multi-point paths with `Once`, `Ping-Pong`, and `Loop` playback plus GPX/KML import & export
  - **Floating Joystick**: 360° system overlay joystick that launches automatically when starting Joystick mode
- **Tri-Datum Conversion & GNSS Telemetry**:
  - Exact bidirectional conversion across `WGS-84`, `GCJ-02`, and `BD-09`
  - Simulated multi-constellation skyplot (`GPS`, `BDS`, `GLONASS`, `Galileo`) and checksum-verified `NMEA-0183` stream (`$GPGGA`, `$GPRMC`, `$GPVTG`, `$GPGSA`)
  - Simultaneous framework injection via `GPS_PROVIDER`, `NETWORK_PROVIDER`, and `FUSED_PROVIDER` (Android 12+)

## Requirements

- Android 8.0+ (API 26+)
- Enable **Developer Options → Select mock location app → Simulation**

## Build

```bash
gradle testDebugUnitTest assembleRelease
```
