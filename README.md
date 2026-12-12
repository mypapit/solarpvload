# Solar PV and Load Calculator

## Introduction

An offline-first Android application for sizing off-grid solar PV arrays, battery banks, MPPT charge controllers, and daily electrical loads with interactive capacity visualizations.

## Overview and Features

**Solar PV and Load Calculator** is a planning tool, built with Kotlin, Jetpack Compose, Material 3 components and spring-based motion, Room (SQLite), and DataStore. Designed for Android API 29 through API 37 with zero cloud dependencies, it provides live engineering feedback, component sizing advice, multi-day battery state-of-charge projections, and local configuration management completely offline.

### Key Features

- **Real-Time Sizing & Live Verdict**: Instantly computes daily solar generation (Wh), daily load demand (Wh), net energy balance, usable battery energy, standby autonomy days, MPPT charge current, and overall system verdict (`BALANCED`, `AT LIMIT`, or `UNDERSIZED`), paired with severity-ranked sizing advice and expandable calculation formulas and assumptions.
- **Comprehensive System Inputs**: Adjust Solar Array power (W) and peak sun hours (h/day), Battery Bank voltage (12 V, 24 V, or 48 V), capacity (Ah), standby autonomy days, and battery chemistry (**LiFePO₄** at 80% DoD, **AGM / Gel lead-acid** at 60% DoD, **Flooded lead-acid** at 50% DoD), Daily Load wattage and run hours, and MPPT Charge Controller rating (A) with system efficiency derate using interactive sliders, quick presets, and numeric fields.
- **Interactive Capacity & Load Visualizations**:
  - **Live Energy-Flow Schematic**: Animated power flow across `Sun -> Array -> MPPT -> Battery -> Load`.
  - **Ideal vs. Configured Battery Capacity**: Visual comparison against standby demand and the ideal +15% safety margin, plus a per-chemistry capacity comparison at the current system voltage.
  - **24-Hour Generation vs. Load Curve**: Daily Wh totals alongside a 24-hour generation and load power profile.
  - **Multi-Day Battery SoC (%) Projection**: Interactive curves for both no-sun standby drain and sunny recharge cycles relative to the safe depth-of-discharge (DoD) floor.
- **Saved Profiles & Appliance Load Builder**: Save, reload, and delete named solar system configurations offline via Room, and build daily demand totals from an interactive appliance load worksheet that applies combined wattage directly into the calculator.
- **Offline-First & Theme Support**: Runs completely locally with no internet or cloud dependencies, and supports Light, Dark, and System theme modes persisted via Jetpack DataStore.

## Screenshots

<table>
  <tr>
    <td align="center" width="33%">
      <img src="screenshots/image-6.png" width="240" alt="Calculator and Live Verdict screen" /><br />
      <strong>Calculator &amp; Live Verdict</strong><br />
      <sub>Summary metrics, verdict badge, and Solar Array inputs</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/image-2.png" width="240" alt="MPPT Charge Controller and Utilization Gauges" /><br />
      <strong>MPPT &amp; Utilization Gauges</strong><br />
      <sub>Controller rating, efficiency slider, and live utilization gauges</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/image-1.png" width="240" alt="Sizing Advice and Calculation Assumptions" /><br />
      <strong>Sizing Advice &amp; Formulas</strong><br />
      <sub>Actionable component advice and calculation assumptions</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="screenshots/image-5.png" width="240" alt="Live Energy-Flow Schematic and Ideal Battery Capacity Graph" /><br />
      <strong>Energy Flow &amp; Battery Capacity</strong><br />
      <sub>Live energy-flow schematic and ideal vs. configured capacity graph</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/image-3.png" width="240" alt="24-Hour Generation vs. Load Curve and Multi-Day SoC Projection" /><br />
      <strong>24-Hour Curve &amp; SoC Projection</strong><br />
      <sub>Daily generation vs. load profile and multi-day SoC chart</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/image-4.png" width="240" alt="Saved Profiles and Appliance Load Builder" /><br />
      <strong>Saved Profiles &amp; Load Builder</strong><br />
      <sub>Offline saved solar setups and appliance load worksheet</sub>
    </td>
  </tr>
</table>

## Credits

- **Author & Copyright**: Copyright © 2026 Mohammad Hafiz bin Ismail ([mypapit@gmail.com](mailto:mypapit@gmail.com))
- **Website**: [https://mypapit.net](https://mypapit.net)
- **Built With**: Kotlin, Jetpack Compose, Material 3, AndroidX Room, and AndroidX DataStore
