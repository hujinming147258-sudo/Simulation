<div align="center">

<img src="docs/assets/app_icon.svg" width="84" height="84" alt="Simulation App Icon" />

# Simulation · LiquidGeo

**液态玻璃风格 Android 4D 运动学定位与多星座 GNSS 遥测模拟器**  
*4D Kinematic Location & Multi-Constellation GNSS Telemetry Simulator for Android*

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-2563EB?style=flat-square&logo=android&logoColor=white)](https://github.com/hujinming147258-sudo/Simulation/releases/tag/v1.0.0)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Liquid%20Glass-2563EB?style=flat-square)](https://github.com/Kyant0/AndroidLiquidGlass)
[![Datums](https://img.shields.io/badge/Datums-WGS--84%20%7C%20GCJ--02%20%7C%20BD--09-475569?style=flat-square)](#3-多星座-gnss-星空图与三系坐标纠偏)
[![License: MIT](https://img.shields.io/badge/License-MIT-64748B?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v1.0.0%20APK-18181B?style=flat-square)](https://github.com/hujinming147258-sudo/Simulation/releases/tag/v1.0.0)

[核心亮点](#核心亮点) · [地图与悬浮摇杆](#1-地图控制浮层悬浮摇杆与巡航预设) · [4D 运动学引擎](#2-4d-运动学微漂移与路径巡航曲线) · [GNSS 与三系纠偏](#3-多星座-gnss-星空图与三系坐标纠偏) · [图源与注入架构](#4-多源地图瓦片与三通道位置注入架构) · [配置与构建](#使用配置与源码构建)

<br/>

<img src="docs/assets/hero_banner.svg" width="100%" alt="Simulation LiquidGeo Hero Banner" />

</div>

---

## 核心亮点

- **连续 4D 运动学轨迹合成**：摒弃生硬的静态坐标瞬移，通过 **Ornstein-Uhlenbeck（OU）均值回归微漂移** 与路径起止加减速、弯道自动减速算法，以 `1–10 Hz` 连续生成自然位移、航向与海拔。
- **三模式全场景控制**：支持 **定点驻留**、**多航点路径巡航**（含 GPX / KML 导入导出）与 **360° 系统悬浮摇杆漫游**，内置静止到高铁 6 档真实速度预设。
- **多星座 GNSS 遥测与三系坐标纠偏**：同步仿真 `GPS / BDS / GLONASS / Galileo` 卫星星空图、载噪比 C/N0 与带校验和的 NMEA-0183 报文，并提供 `WGS-84 ↔ GCJ-02 ↔ BD-09` 实时双向无损转换。
- **三通道标准注入与极简液态玻璃 UI**：通过 Android 标准 Mock Location API 同步注入 `GPS`、`NETWORK` 与 Android 12+ `FUSED` 三通道；采用浅/深双模式光学液态玻璃界面，支持 **简体中文 / 繁體中文 / English** 三语切换。

---

## 1. 地图控制浮层、悬浮摇杆与巡航预设

[`MapScreen`](app/src/main/java/com/liquidgeo/app/ui/screens/MapScreen.kt)、[`RouteScreen`](app/src/main/java/com/liquidgeo/app/ui/screens/RouteScreen.kt) 与 [`JoystickOverlayManager`](app/src/main/java/com/liquidgeo/app/service/JoystickOverlayManager.kt) 在原生 Compose 瓦片地图 [`LiquidTileMap`](app/src/main/java/com/liquidgeo/app/ui/map/LiquidTileMap.kt) 上叠加通透液态玻璃浮层，实时折射底层地图光影。

<div align="center">
  <img src="docs/assets/map_joystick_showcase.svg" width="100%" alt="Simulation MapScreen HUD, 360° Floating Joystick & 6 Speed Presets" />
</div>

| 模拟模式 | 交互行为 | 控制方式与扩展能力 |
| :--- | :--- | :--- |
| **定点驻留（Static）** | 锚定目标点并叠加有界 OU 微漂移，模拟真实静置信号抖动 | 地图轻点落针、关键词检索或直接粘贴 `纬度,经度` |
| **路径巡航（Route）** | 沿多航点平滑推进，过弯自动降速并同步合成海拔变化 | 支持 `单次到达 / 往返折返 / 闭合循环` 与 `GPX / KML` 导入导出 |
| **摇杆漫游（Joystick）** | 360° 悬浮控制盘连续改变航向与速度，支持跨应用实时操控 | 6 档速度预设：`静止 · 步行 · 慢跑 · 骑行 · 驾车 · 高铁` |

---

## 2. 4D 运动学微漂移与路径巡航曲线

[`KinematicEngine`](app/src/main/java/com/liquidgeo/app/engine/KinematicEngine.kt) 负责全链路运动状态推进，确保经纬度、瞬时速度、航向角（Bearing）与高程（MSL）在物理上连续自洽。

<div align="center">
  <img src="docs/assets/kinematic_telemetry.svg" width="100%" alt="Simulation 4D OU Micro-Drift Trajectory & Route Cruise Velocity Curve" />
</div>

- **OU 随机游走微漂移（`θ = 0.55`, `σ = 3.0m`）**：驻留状态坐标围绕锚点平滑回归，有效消除静止读数完全冻结或异常跳变的问题。
- **平滑巡航速度包络**：起止段采用缓入/缓出（Ease-In/Out）曲线，接近航点拐角时自动计算夹角并执行弯道减速，再柔和恢复至目标巡航速度。
- **可调刷新频率**：支持 `1–10 Hz` 输出步进，兼顾流畅轨迹测试与低功耗后台运行。

---

## 3. 多星座 GNSS 星空图与三系坐标纠偏

[`TelemetryScreen`](app/src/main/java/com/liquidgeo/app/ui/screens/TelemetryScreen.kt)、[`GnssTelemetrySimulator`](app/src/main/java/com/liquidgeo/app/engine/GnssTelemetrySimulator.kt) 与 [`CoordConverter`](app/src/main/java/com/liquidgeo/app/engine/CoordConverter.kt) 面向 LBS 开发与地图调试提供完整的底层坐标与卫星观测面板。

<div align="center">
  <img src="docs/assets/gnss_ui_showcase.svg" width="100%" alt="Simulation Multi-Constellation GNSS Skyplot, Tri-Datum Matrix & 3-Tab AppleDockBar" />
</div>

- **多星座星空图与载噪比**：`GnssSkyplotCanvas` 与 `SatelliteCn0Bar` 实时绘制 `GPS / BDS / GLONASS / Galileo` 仰角/方位角分布与 `dB-Hz` 载噪比强度。
- **标准 NMEA-0183 报文**：自动生成带 XOR 校验和的 `$GPGGA` · `$GPRMC` · `$GPVTG` · `$GPGSA` 完整帧，支持一键复制用于日志联调。
- **三系坐标实时纠偏**：在 `WGS-84`（国际 GPS 原始坐标）、`GCJ-02`（国测局火星坐标，高德/腾讯地图）与 `BD-09`（百度二次加密坐标）之间即时转换并支持单点复制。
- **三栏对称液态玻璃底栏**：`AppleDockBar` 居中排布 `地图 · 收藏 · 设置` 三大主页面，内置实机 GPS 归位按钮以清晰区分真实设备坐标与模拟锚点。

---

## 4. 多源地图瓦片与三通道位置注入架构

[`SettingsScreen`](app/src/main/java/com/liquidgeo/app/ui/screens/SettingsScreen.kt)、[`SavedPlacesScreen`](app/src/main/java/com/liquidgeo/app/ui/screens/SavedPlacesScreen.kt) 与 [`MockLocationService`](app/src/main/java/com/liquidgeo/app/service/MockLocationService.kt) 支撑多图源本地缓存与高可靠后台位置注入。

<div align="center">
  <img src="docs/assets/saved_settings_architecture.svg" width="100%" alt="Simulation Tile Sources, Signal Environments & Tri-Provider Injection Architecture" />
</div>

- **4 套地图瓦片源 + 本地磁盘缓存**：[`MapTileCache`](app/src/main/java/com/liquidgeo/app/ui/map/MapTileCache.kt) 支持 `高德标准 · OSM 浅色 · OSM 深色 · OSM 原版` 快速切换，流畅缩放不卡顿。
- **3 类 GNSS 信号遮挡仿真**：支持切换 `开阔天空 · 城市楼宇 · 室内弱信号`，自动联动水平精度（HDOP / Accuracy）与可见星数量。
- **常用地点与路线库**：通过 [`LocalGeoStore`](app/src/main/java/com/liquidgeo/app/data/local/LocalGeoStore.kt) 本地保存收藏地点与巡航路线，支持 [`GpxKmlSerializer`](app/src/main/java/com/liquidgeo/app/engine/GpxKmlSerializer.kt) 标准格式导入导出。

---

## 使用配置与源码构建

### 目录结构

```text
app/src/main/java/com/liquidgeo/app/
├── MainActivity.kt                  # 3 栏液态玻璃底栏、三语环境与主题挂载
├── data/
│   ├── local/LocalGeoStore.kt       # 收藏地点、历史路线与设置本地持久化
│   ├── model/GeoModels.kt           # 主题配色、速度档位、坐标系与遥测数据模型
│   └── remote/GeocodingService.kt   # 地名检索与坐标解析
├── engine/
│   ├── KinematicEngine.kt           # 4D OU 随机微漂移与路径巡航运动学引擎
│   ├── GnssTelemetrySimulator.kt    # 多星座星历、C/N0 与 NMEA-0183 报文生成
│   ├── CoordConverter.kt            # WGS-84 / GCJ-02 / BD-09 双向转换
│   └── GpxKmlSerializer.kt          # GPX / KML 轨迹文件序列化与导入导出
├── service/
│   ├── MockLocationService.kt       # 前台常驻三通道位置注入服务
│   ├── JoystickOverlayManager.kt    # 360° 系统悬浮摇杆窗口管理
│   └── SimulationStateHub.kt        # 跨界面实时遥测状态总线
└── ui/
    ├── glass/                       # GlassTheme / LiquidComponents / 光学折射底栏
    ├── map/                         # LiquidTileMap 原生 Compose 瓦片渲染与缓存
    ├── i18n/SimStrings.kt           # 简体中文 / 繁體中文 / English 三语资源
    └── screens/                     # Map / Route / Telemetry / SavedPlaces / Settings
```

### 设备启用步骤（仅需 2 步）
1. 在 Android 8.0+（`API 26+`）设备下载安装预编译安装包：[`Simulation_v1.0.0.apk`](https://github.com/hujinming147258-sudo/Simulation/releases/tag/v1.0.0)
2. 打开 **系统设置 → 开发者选项 → 选择模拟位置信息应用 → Simulation**（如需使用悬浮摇杆，请同时授予悬浮窗权限）

<details>
<summary>源码测试与 Release 构建命令</summary>

```bash
git clone https://github.com/hujinming147258-sudo/Simulation.git
cd Simulation
gradle testDebugUnitTest assembleRelease
```

</details>

---

## License

本项目基于 [MIT License](LICENSE) 开源。
