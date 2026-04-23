# PyClima Explorer+ — Flutter Migration PRD
**Product Requirements Document for AI Agent Implementation**
**Source:** `app.py` (Streamlit, ~2636 lines) → **Target:** Flutter (Cross-platform)
**Version:** 1.0 | **Date:** 2026-04-15

---

## 1. Executive Summary

PyClima Explorer+ is a scientific climate data analytics platform originally built with Python/Streamlit. It ingests NetCDF (.nc/.nc4) climate files, runs statistical and ML analysis on the data, and renders interactive 2D/3D visualizations. This PRD provides a complete, implementation-ready specification for migrating the entire application to Flutter — targeting iOS, Android, and Desktop (macOS/Windows/Linux). A FastAPI backend handles all heavy computation (NetCDF parsing, numpy/xarray operations, ML models); Flutter handles all UI, navigation, state, and visualization rendering.

---

## 2. Source App Architecture Reference

### 2.1 Overall Structure (`app.py`)
```
app.py (2636 lines)
├── CSS Theme + Design System (lines 25–359)
├── Helper Functions (lines 366–493)
│   ├── load_netcdf() — multi-engine loader
│   ├── list_climate_vars()
│   ├── detect_lat_lon()
│   ├── detect_time()
│   ├── slice_dataset_time()
│   ├── get_2d_slice()
│   ├── anomaly_detection() — Z-score
│   ├── trend_analysis() — linear regression
│   └── plotly_dark_layout()
├── Sidebar (lines 496–678)
│   ├── View Gate (Student/Researcher chooser)
│   ├── File Upload
│   ├── Settings Panel (view-dependent)
│   └── Sample NetCDF Links
├── Main Area — Hero Banner (lines 683–708)
├── Dataset Loader + Time Filter (lines 760–870)
├── Variable Selector (lines 872–893)
└── 7 Analysis Tabs (lines 898–2634)
    ├── Tab 1: Map Atlas (Spatial Heatmap + Animation)
    ├── Tab 2: Time Studio (Temporal Analysis)
    ├── Tab 3: ML Insights (Event Detector, Insight Layer, Model Comparison)
    ├── Tab 4: Compare Lab (Side-by-side datasets / timesteps)
    ├── Tab 5: Story Mode (Guided climate narrative)
    ├── Tab 6: 3D Orbit (Globe + 3D Terrain Surface)
    └── Tab 7: Dataset Intel (Metadata explorer)
```

---

## 3. System Architecture (Flutter + FastAPI)

### 3.1 High-Level Architecture
```
┌────────────────────────────────────────────────────┐
│                  Flutter App                        │
│  ┌─────────────┐  ┌──────────────┐  ┌───────────┐  │
│  │  Navigation │  │  State Mgmt  │  │  Widgets  │  │
│  │  (GoRouter) │  │  (Riverpod)  │  │  (Custom) │  │
│  └─────────────┘  └──────────────┘  └───────────┘  │
│  ┌──────────────────────────────────────────────┐   │
│  │           Chart Layer (flutter_chart /        │   │
│  │           fl_chart + webview for Plotly)      │   │
│  └──────────────────────────────────────────────┘   │
└────────────────────┬───────────────────────────────┘
                     │ HTTP (REST + SSE)
┌────────────────────▼───────────────────────────────┐
│               FastAPI Backend                       │
│  ┌──────────┐  ┌──────────┐  ┌───────────────────┐ │
│  │  /upload │  │ /analyze │  │  /compute (heavy)  │ │
│  └──────────┘  └──────────┘  └───────────────────┘ │
│  ┌──────────────────────────────────────────────┐   │
│  │   xarray · numpy · scipy · pandas · sklearn  │   │
│  └──────────────────────────────────────────────┘   │
└────────────────────────────────────────────────────┘
```

### 3.2 Flutter Package Stack
| Concern | Package |
|---|---|
| State Management | `flutter_riverpod` |
| Routing | `go_router` |
| HTTP Client | `dio` |
| File Picker | `file_picker` |
| Charts (2D) | `fl_chart` |
| Charts (Interactive/Plotly) | `flutter_inappwebview` (render Plotly HTML) |
| Heatmaps | Custom `CustomPainter` or `flutter_heatmap` |
| 3D Globe | WebView embedding Plotly Scattergeo |
| Data Tables | `data_table_2` |
| Color/Theme | Custom design system (see Section 5) |
| Download/Share | `share_plus` + `path_provider` |
| Offline Storage | `hive` or `shared_preferences` |

---

## 4. Backend API Specification (FastAPI)

Build a FastAPI server that exposes the following endpoints. The Flutter app calls these exclusively. All Python logic from `app.py` lives here.

### 4.1 `POST /api/upload`
Upload one or more NetCDF files.

**Request:** `multipart/form-data` with one or more `files[]` fields.

**Logic (from `load_netcdf()`, lines 367–420):**
- Try engines: `scipy` → `netcdf4` → `h5netcdf`
- For each engine, try `decode_times=True` then `decode_times=False`
- On `decode_times=False`, cast cftime coords to float64
- Load fully into memory (`ds.load()`)
- Return dataset summary

**Response:**
```json
{
  "session_id": "uuid",
  "datasets": [
    {
      "filename": "air.mon.mean.nc",
      "variables": ["air"],
      "lat_dim": "lat",
      "lon_dim": "lon",
      "time_dim": "time",
      "time_steps": 900,
      "lat_count": 73,
      "lon_count": 144,
      "size_mb": 29.8,
      "time_labels": ["1948-01-01", "1948-02-01", "..."],
      "global_attrs": {"title": "...", "source": "..."},
      "variables_detail": [
        {
          "name": "air",
          "long_name": "Air temperature",
          "units": "degC",
          "dims": ["time", "lat", "lon"],
          "shape": [900, 73, 144],
          "dtype": "float32"
        }
      ],
      "coordinates": [
        {"name": "lat", "size": 73, "min": -90.0, "max": 90.0, "dtype": "float32"},
        {"name": "lon", "size": 144, "min": 0.0, "max": 357.5, "dtype": "float32"},
        {"name": "time", "size": 900, "min": "...", "max": "...", "dtype": "datetime64"}
      ]
    }
  ]
}
```

### 4.2 `POST /api/heatmap`
Get 2D spatial slice for a given variable and time index.

**Request:**
```json
{
  "session_id": "uuid",
  "filename": "air.mon.mean.nc",
  "variable": "air",
  "time_index": 42,
  "time_start_idx": 0,
  "time_end_idx": 899
}
```

**Logic (from `get_2d_slice()`, lines 456–461; color range from lines 997–1050):**
- `isel({time_dim: time_index})` then `mean()` over non-lat/lon dims
- Compute global vmin/vmax by sampling 10 frames across the full time range

**Response:**
```json
{
  "lats": [-90.0, -87.5, "..."],
  "lons": [0.0, 2.5, "..."],
  "values": [[...row...], "..."],
  "vmin": -30.2,
  "vmax": 32.1,
  "units": "degC",
  "date_label": "1995-06-01",
  "lat_count": 73,
  "lon_count": 144
}
```

### 4.3 `POST /api/timeseries`
Compute global time series with trend + anomalies.

**Request:**
```json
{
  "session_id": "uuid",
  "filename": "air.mon.mean.nc",
  "variable": "air",
  "aggregation": "mean",
  "rolling_window": 3,
  "anomaly_threshold": 2.0,
  "time_start_idx": 0,
  "time_end_idx": 899
}
```

**Logic (from Tab 2, lines 1281–1384):**
- Aggregate over spatial dims: `mean | max | min | std`
- Rolling average via `pd.Series.rolling()`
- `trend_analysis()`: `np.polyfit(x, y, 1)` → slope, intercept
- `anomaly_detection()`: Z-score > threshold
- Monthly mean breakdown if ≥ 24 steps

**Response:**
```json
{
  "time_labels": ["1948-01-01", "..."],
  "values": [270.1, "..."],
  "rolling": [null, null, 270.0, "..."],
  "trend": [269.8, 270.0, "..."],
  "anomaly_mask": [false, false, true, "..."],
  "slope": 0.00014,
  "intercept": 269.9,
  "total_change": 0.126,
  "anomaly_count": 34,
  "anomaly_pct": 3.77,
  "monthly_means": [270.1, 271.2, "..."],
  "units": "degC"
}
```

### 4.4 `POST /api/ml_events`
Detect climate events (Event Detector sub-tab).

**Request:**
```json
{
  "session_id": "uuid",
  "filename": "air.mon.mean.nc",
  "variable": "air",
  "anomaly_threshold": 2.0,
  "spell_length": 3,
  "time_start_idx": 0,
  "time_end_idx": 899
}
```

**Logic (from lines 1440–1512):**
1. Extreme point anomalies: `|z| > threshold`
2. Prolonged warm spells: consecutive `z > threshold * 0.6` for ≥ `spell_length` steps
3. Rapid shifts: `|diff| > 2.0 * std(diffs)`
4. All-time record highs/lows: running max/min

**Response:**
```json
{
  "time_labels": ["..."],
  "ts_values": [270.1, "..."],
  "trend": [270.0, "..."],
  "events": [
    {
      "step": 42,
      "date": "1995-06-01",
      "type": "Extreme High",
      "value": "273.4 degC",
      "z_score": "+2.81σ",
      "severity": "Critical"
    }
  ],
  "summary": {
    "total": 18,
    "extreme_anomalies": 7,
    "record_breaks": 4,
    "rapid_shifts": 7
  },
  "units": "degC"
}
```

### 4.5 `POST /api/ml_insight`
Statistical summary (Insight Layer sub-tab).

**Logic (from lines 1562–1700 — the insight layer):**
- Percentiles (5th, 25th, 50th, 75th, 95th)
- Decadal means if ≥ 120 steps
- Variance ratio, signal-to-noise ratio
- Seasonal pattern strength

**Response:** JSON with all insight metrics.

### 4.6 `POST /api/ml_models`
Model Comparison sub-tab — train and compare forecast models.

**Logic (from lines 1700–1882):**
- Train/test split: 80% / 20%
- Models: Linear Regression, Moving Average, Exponential Smoothing, Polynomial (deg 2)
- For each: compute RMSE on test set, forecast N steps ahead
- Return best model, all RMSEs, all forecasts, residuals for best model

**Request:**
```json
{
  "session_id": "uuid",
  "filename": "air.mon.mean.nc",
  "variable": "air",
  "forecast_steps": 24,
  "time_start_idx": 0,
  "time_end_idx": 899
}
```

**Response:**
```json
{
  "n_train": 720,
  "n_test": 180,
  "models": {
    "Linear": {"rmse": 0.412, "forecast": [270.2, "..."], "test_preds": ["..."]},
    "MovingAvg": {"rmse": 0.381, "forecast": [270.1, "..."], "test_preds": ["..."]},
    "ExpSmoothing": {"rmse": 0.356, "forecast": [270.3, "..."], "test_preds": ["..."]},
    "Polynomial": {"rmse": 0.391, "forecast": [270.0, "..."], "test_preds": ["..."]}
  },
  "best_model": "ExpSmoothing",
  "improvement_pct": 6.6,
  "residuals": [0.01, -0.02, "..."],
  "ts_values": [270.1, "..."],
  "time_labels": ["..."],
  "units": "degC"
}
```

### 4.7 `POST /api/compare`
Comparison Mode — two datasets or two timesteps.

**Mode A (two datasets):**
```json
{
  "session_id": "uuid",
  "filename_a": "file1.nc",
  "filename_b": "file2.nc",
  "variable": "air",
  "time_start_idx": 0,
  "time_end_idx": 899
}
```

**Mode B (two timesteps):**
```json
{
  "session_id": "uuid",
  "filename": "file1.nc",
  "variable": "air",
  "time_index_a": 0,
  "time_index_b": 450
}
```

**Logic (from lines 1886–2060):**
- Get 2D mean spatial slice for each
- Compute difference map (B − A)
- Statistics: warming cells, cooling cells, max anomaly, net change
- Flatten both for histogram distribution

**Response:**
```json
{
  "lats": ["..."],
  "lons": ["..."],
  "z_a": [["..."]],
  "z_b": [["..."]],
  "diff": [["..."]],
  "label_a": "1990-01-01",
  "label_b": "2020-01-01",
  "stats_a": {"mean": 270.1, "std": 3.2},
  "stats_b": {"mean": 270.9, "std": 3.4},
  "diff_stats": {
    "net_change": 142.3,
    "warming_cells": 7200,
    "cooling_cells": 3312,
    "warming_pct": 68.5,
    "cooling_pct": 31.5,
    "max_anomaly": 4.21
  },
  "hist_a": {"bins": ["..."], "counts": ["..."]},
  "hist_b": {"bins": ["..."], "counts": ["..."]},
  "units": "degC"
}
```

### 4.8 `POST /api/story`
Story Mode — pre-compute all chapter data.

**Logic (from lines 2063–2343):**
- Spatial mean time series
- Trend analysis
- Top-3 hottest and top-3 coldest anomaly events with spatial maps
- Forecast chapter with 95% CI band

**Response:**
```json
{
  "dataset_name": "air.mon.mean.nc",
  "variable": "air",
  "long_name": "Air temperature",
  "units": "degC",
  "time_labels": ["..."],
  "ts_values": [270.1, "..."],
  "trend": [269.8, "..."],
  "slope": 0.00014,
  "total_change": 0.126,
  "mean": 270.4,
  "std": 3.1,
  "anomaly_threshold": 2.0,
  "anomaly_count": 34,
  "anomaly_pct": 3.77,
  "z_scores": [0.1, -0.2, "..."],
  "top_hot_events": [
    {
      "step": 234, "date": "1988-07-01", "value": 273.9, "z_score": 2.94,
      "spatial_z": [["..."]], "spatial_lats": ["..."], "spatial_lons": ["..."]
    }
  ],
  "top_cold_events": ["...same structure..."],
  "forecast": {
    "future_steps": 30,
    "future_values": ["..."],
    "ci_upper": ["..."],
    "ci_lower": ["..."]
  }
}
```

### 4.9 `POST /api/globe`
3D Globe and 3D Terrain data.

**Logic (from lines 2345–2571):**
- Get 2D spatial slice at given time index
- Flatten to (lon, lat, val) point list, filter NaN
- Subsample to point cap
- Return terrain subsampled grid for surface plot

**Request:**
```json
{
  "session_id": "uuid",
  "filename": "air.mon.mean.nc",
  "variable": "air",
  "time_index": 42,
  "point_cap": 16000,
  "terrain_max_pts": 80
}
```

**Response:**
```json
{
  "globe_points": {
    "lons": ["..."],
    "lats": ["..."],
    "values": ["..."]
  },
  "terrain": {
    "lon_grid": [["..."]],
    "lat_grid": [["..."]],
    "z_grid": [["..."]]
  },
  "vmin": -30.2,
  "vmax": 32.1,
  "units": "degC",
  "date_label": "1995-06-01",
  "marker_size": 5
}
```

### 4.10 `DELETE /api/session/{session_id}`
Clean up server-side cached datasets.

---

## 5. Design System (Flutter Implementation)

### 5.1 Color Palette
Derived exactly from app.py CSS variables (lines 28–43):

```dart
// lib/theme/app_colors.dart
class AppColors {
  static const bg0 = Color(0xFF050814);
  static const bg1 = Color(0xFF0B1021);
  static const bg2 = Color(0xFF121A31);
  static const glass = Color(0xB30D1324);      // rgba(13,19,36, 0.70)
  static const line = Color(0x3D749FFF);        // rgba(116,159,255, 0.24)
  static const lineStrong = Color(0x7374D4FF);  // rgba(116,212,255, 0.45)
  static const textPrimary = Color(0xFFE9F2FF);
  static const textMuted = Color(0xFF8FA4C7);
  static const electric = Color(0xFF55A6FF);
  static const cyan = Color(0xFF2DD4BF);
  static const amber = Color(0xFFF59E0B);
  static const lime = Color(0xFF22C55E);
  static const rose = Color(0xFFF43F5E);

  // Badge colors
  static const badgeBlue = Color(0xFF9FCBFF);
  static const badgeCyan = Color(0xFF82F5FF);
  static const badgeGreen = Color(0xFF8CF6BD);
  static const badgeAmber = Color(0xFFFFD782);
  static const badgeRed = Color(0xFFFFB0BA);
}
```

### 5.2 Typography
```dart
// lib/theme/app_typography.dart
// Headline / mono: Space Mono (Google Fonts)
// Body: Sora (Google Fonts)
// Use google_fonts package

final monoStyle = GoogleFonts.spaceMono(
  color: AppColors.textPrimary,
  letterSpacing: 0.01,
);
final bodyStyle = GoogleFonts.sora(
  color: AppColors.textPrimary,
);
```

### 5.3 Gradient Backgrounds
```dart
// Main background (lines 52–58 of app.py):
BoxDecoration(
  gradient: LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xFF050814), Color(0xFF0B1021), Color(0xFF0C1429)],
    stops: [0.0, 0.46, 1.0],
    transform: GradientRotation(160 * pi / 180),
  ),
)
```

### 5.4 Card Widget
```dart
// Reusable widget — maps to .card and .card-accent CSS classes
// Border: 1px solid rgba(116,167,255, 0.18)
// BorderRadius: 14
// BoxShadow: 0 14px 28px rgba(4,10,23, 0.36)
// Hover → translateY(-2px), border brightens
// card-accent → leftBorder: 3px solid AppColors.electric
// card-warn   → leftBorder: 3px solid AppColors.amber
// card-success→ leftBorder: 3px solid AppColors.lime
```

### 5.5 Badge Widget
```dart
// Pill shape, uppercase, letter-spacing
// Variants: blue, cyan, green, amber, red
// Maps from lines 200–215 of app.py
```

### 5.6 Metric Card Widget
Maps directly from Streamlit's `st.metric()` usage across all tabs. Build a `MetricCard` widget with:
- Title (muted, small)
- Primary value (large, white)
- Delta value (green/red with ↑↓ arrow)
- Glass background, hover lift animation

---

## 6. Screen & Navigation Structure

### 6.1 Route Map
```
/ (Splash / View Gate)
  ↓ select Student | Researcher → proceed
/home
  ├── /home/upload         (no file state)
  └── /home/dashboard      (file loaded)
        ├── Tab 0: /map-atlas
        ├── Tab 1: /time-studio
        ├── Tab 2: /ml-insights
        │     ├── SubTab: event-detector
        │     ├── SubTab: insight-layer
        │     └── SubTab: model-comparison
        ├── Tab 3: /compare-lab
        ├── Tab 4: /story-mode
        ├── Tab 5: /3d-orbit
        └── Tab 6: /dataset-intel
```

### 6.2 Navigation Implementation
- Use `go_router` with `StatefulShellRoute` for the 7-tab structure
- Bottom nav bar (mobile) / Side nav rail (tablet/desktop)
- Tab bar identical to app.py (7 labeled tabs, Space Mono font)

---

## 7. Screen Specifications

### 7.1 View Gate Screen
**Source:** lines 499–555

This is the entry screen shown before any content. Users must select a mode to proceed.

**Layout:**
- Hero card: "Choose Your Lens: Student or Researcher"
- Hero rail showing 4 stats: Data Native / Visual Stack / Core Engine / Mode Switch
- Two side-by-side cards: Student View card (blue accent) | Researcher View card (green accent)
- Radio selector: Student | Researcher (horizontal)
- "Proceed to Dashboard" primary CTA button
- After tapping, save mode to local state, navigate to `/home`

**State:**
- `selectedView: ViewMode { student, researcher }` — persisted in `shared_preferences`
- Sidebar "Switch View" button resets this and shows gate again

---

### 7.2 Landing / Upload Screen
**Source:** lines 712–757

Shown when `uploadedFiles` is empty.

**Layout:**
- Hero banner ("Climate Intelligence, Reimagined")
- 5 badge pills: NetCDF Native · 3D Visualisation · ML Insights · Story Mode · Anomaly Detector
- Hero rail: 4 nodes (Spatial Domain / Temporal Domain / ML Layer / Visual Layer)
- 2 rows of 3 feature cards:
  - Row 1: 🗺️ Spatial Viz | 📈 Temporal Analysis | 🤖 ML Pattern Detection
  - Row 2: 🕹️ Story Mode | ⚖️ Comparison Mode | 🌐 3D Globe
- Upload CTA info banner at bottom

**Upload Button:**
- `file_picker` with allowed extensions: `.nc`, `.nc4`, `.netcdf`, `.cdf`
- Support multi-file selection
- On selection → `POST /api/upload` → spinner → navigate to dashboard

---

### 7.3 Sidebar / Drawer
**Source:** lines 556–678

On mobile: slide-in drawer. On tablet/desktop: persistent left rail.

**Sections:**
1. **Header**: "PyClima Explorer+" gradient title, "Visual Analytics Lab" subtitle
2. **View Badge**: shows current mode (cyan = Student, green = Researcher)
3. **Switch View button**: resets to View Gate
4. **Data Input**: File upload widget (re-upload or add more files)
5. **Settings** (view-dependent):
   - *Student mode*: Anomaly Z-score slider (1.0–4.0, step 0.2, default 2.4), Colorscale picker (RdYlBu_r / Viridis / Plasma), Show grid checkbox, collapsible quick-start guide
   - *Researcher mode*: Anomaly Z-score slider (0.5–6.0, step 0.1, default 2.0), Full colorscale picker (9 options), Show grid checkbox, collapsible research workflow
6. **Time Range Filter** (shown only if active dataset has time dim):
   - Toggle checkbox: "Apply time range to all plots"
   - Range slider: start–end index
   - Caption showing date labels
7. **Sample NetCDF Files**: 5 downloadable links with descriptions:
   - 🌡️ Air Temp (NCEP) — air.mon.mean.nc — ~30 MB
   - 🌊 Sea Surface Temp — sst.mnmean.nc — ~30 MB
   - 🌧️ Precipitation — precip.mon.mean.nc — ~10 MB
   - 💨 U-Wind 850hPa — uwnd.mon.mean.nc — ~25 MB
   - 📊 Xarray example — air_temperature.nc — ~2 MB
8. **Footer**: Team Algorythms credit (Vivek Patnaik · Ritesh Kumar Gouda · Anurag Panigrahi)

---

### 7.4 Dashboard Header (Persistent)
**Source:** lines 782–893

Always shown above the tab bar when a dataset is loaded.

**Elements:**
1. Dataset selector dropdown (only if multiple files loaded)
2. Five metric cards in a row:
   - Variables (count)
   - Lat points (count)
   - Lon points (count)
   - Time steps (count or "—")
   - Data size (MB)
3. Variable selector: `🔬 Climate variable` dropdown with all non-coordinate variables
4. Workflow insight box (view-dependent):
   - Student: "Start with Spatial Map, click a location, then verify the trend in Temporal Analysis."
   - Researcher: "Start with Comparison + ML Insights, then inspect high-signal regions in 3D View."

---

### 7.5 Tab 1 — Map Atlas (Spatial Heatmap)
**Source:** lines 920–1275

**Controls Row:**
- ▶ Play / ⏹ Stop button (left)
- Time slider 0 → (t_len-1) with current frame index (center, disabled while playing)
- Speed selector: Slow / Normal / Fast (right) — delays: 0.6s / 0.28s / 0.08s
- Date label display: "📅 1995-06-01 | Step 43 / 900" (Space Mono, blue, centered)

**Main Visualization:**
- Interactive heatmap (lon × lat grid)
- Color scale from `colorscale` sidebar setting
- Fixed vmin/vmax across all animation frames (compute once on load)
- Grid lines toggled by `show_grid` sidebar setting
- Latitude axis labels on Y, longitude on X
- Colorbar with variable name + units

**Click-to-Analyze (Tap Interaction):**
When user taps a point on the heatmap:
- Snap to nearest grid lat/lon
- Show local climate analysis panel below map:
  - Heading: "📍 Location Analysis (lat°, lon°)"
  - Local time series chart: historical values (blue line) + trend (amber dashed) + anomaly markers (red circles)
  - Metric cards: Trend slope, Local mean, Local std, Anomaly count
  - Expandable "🔮 Local Forecast (+30 steps)": forecast line (green dashed) + 95% CI band + projected value insight box
  - "✖ Clear selection" button

**Animation Loop:**
- When playing: auto-advance frame → call `POST /api/heatmap` for next frame → update chart → schedule next frame after delay
- Stop at last frame automatically

**Data Flow:**
- On variable select or time index change: `POST /api/heatmap` → render heatmap grid
- On tap: extract lat/lon from tap coordinates → call `/api/timeseries` with `lat`/`lon` params → render local series

---

### 7.6 Tab 2 — Time Studio (Temporal Analysis)
**Source:** lines 1278–1384

**Controls:**
- Aggregation method dropdown: Global Mean / Global Max / Global Min / Global Std
- Rolling average window slider: 1–24

**Main Chart:**
Multi-trace line chart:
- Raw series (blue, opacity 0.6)
- Rolling average (cyan, only if window > 1)
- Trend line (amber dashed)
- Anomaly markers (red circle-open, size 8)

**Metric Row (4 cards):**
- Trend direction: "↑" or "↓" + slope per step as delta
- Total change: `slope × n_steps`
- Anomalies detected: count
- % time anomalous: percentage

**Seasonal Breakdown** (shown only if time steps ≥ 24 and time has month attribute):
- Bar chart: 12 months (Jan–Dec) × mean value
- Blue sequential color scale

**Data Flow:** `POST /api/timeseries` on any control change.

---

### 7.7 Tab 3 — ML Insights
**Source:** lines 1387–1882

Three sub-tabs:

#### Sub-tab A: Event Detector
**Controls:**
- Anomaly threshold slider (σ)
- Min spell length slider (2–10 steps)

**Metric Row (4 cards):** Total events / Extreme anomalies / Record breaks / Rapid shifts

**Event Timeline Chart:**
- Base line series (blue)
- Trend line (amber dashed)
- Color-coded event markers:
  - 🔴 Extreme High → `#ef4444`
  - 🔵 Extreme Low → `#3b82f6`
  - 🟠 Warm Spell → `#f97316`
  - 📈 Rapid Rise → `#10b981`
  - 📉 Rapid Drop → `#a78bfa`
  - 🏆 Record High → `#fbbf24`
  - ❄️ Record Low → `#67e8f9`

**Event Table:** Scrollable data table — Step | Date | Type | Value | Z-score | Severity

**Data Flow:** `POST /api/ml_events` on threshold/spell-length change.

#### Sub-tab B: Insight Layer
Statistical deep-dive panel:
- All statistical metrics returned by `/api/ml_insight`
- Key percentiles (5, 25, 50, 75, 95) displayed as horizontal bar or table
- Decadal means chart (if ≥ 120 steps): bar chart per decade
- Signal-to-noise ratio card
- Variance decomposition

#### Sub-tab C: Model Comparison
**Controls:** Forecast steps slider (6–60)

**Training Status:** Progress indicator while fetching

**RMSE Comparison Bar Chart:** One bar per model, color-coded

**Forecast Chart:** Multi-line chart:
- Historical (blue)
- Each model forecast (different colors, best model solid, others dashed)

**Residuals Chart (best model):** Bar chart — positive residuals red, negative blue, zero line dashed

**Winner Summary Card** (green accent):  
"🏆 ExpSmoothing wins with RMSE = 0.00356 — 6.6% better than the next-best model. Best forecast in 24 steps: 271.4 degC"

**Data Flow:** `POST /api/ml_models` on forecast steps change.

---

### 7.8 Tab 4 — Compare Lab
**Source:** lines 1886–2060

**Mode Selector (segmented control):**
- "Two uploaded datasets" | "Two time steps from one dataset"

#### Mode A — Two Datasets
- Requires 2+ uploaded files
- Dataset A dropdown | Dataset B dropdown
- Variable selector (common variables only)
- Side-by-side heatmaps: A (left) | B (right), shared vmin/vmax, colorbar only on right
- Metric cards under each: Mean / Std
- **Difference Map (B − A):** Diverging colorscale (RdBu_r), centered at 0
- **Difference Metrics (4 cards):** Net change / Warming cells (count + %) / Cooling cells (count + %) / Max anomaly
- **Distribution Comparison:** Overlaid histogram (A = blue opacity 0.7 | B = cyan opacity 0.7)

#### Mode B — Two Timesteps
- Time step A slider | Time step B slider (per dataset)
- Same layout as Mode A but labels show date strings

**Data Flow:** `POST /api/compare` on any selection change.

---

### 7.9 Tab 5 — Story Mode
**Source:** lines 2063–2343

**Concept:** Paginated guided narrative with chapter cards and charts.

**Chapter Navigation:**
- Previous / Next chapter buttons
- Chapter indicator: "Chapter X / Y"
- Chapter title in Space Mono (large, top)
- Badge pill (color-coded by chapter type)
- Rich text body (HTML-parsed, with bold tags)

**Chapters (built from `/api/story` response):**

| Chapter | Badge | Chart Type |
|---|---|---|
| 1: Meet the Dataset | badge-blue | Overview line chart |
| 2: Long-Term Trend | badge-amber | Line + trend line |
| 3: Anomaly Landscape | badge-red | Z-score bar chart (red/blue/slate) + threshold lines |
| 4–6: Top 3 Hot Events | badge-red | Event-in-context (time series + star marker) + spatial anomaly heatmap side-by-side |
| 7–9: Top 3 Cold Events | badge-cyan | Same structure as hot events |
| Final: Forecast | badge-green | Historical + trend + forecast line + 95% CI band |

**Chart rendering per type:**
- `overview` / `trend`: fl_chart `LineChart` with proper styling
- `anomalies`: fl_chart `BarChart` with color-coded bars + threshold h-lines
- `spatial`: left column = time series with star marker; right column = heatmap via `CustomPainter`
- `forecast`: fl_chart `LineChart` with CI filled area using `LineTouchData`

---

### 7.10 Tab 6 — 3D Orbit (Globe + Terrain)
**Source:** lines 2345–2571

**Implementation Strategy:** Use `flutter_inappwebview` to render a local HTML page that embeds Plotly.js. The Flutter app:
1. Fetches globe data from `POST /api/globe`
2. Injects the data into a local Plotly HTML template as JSON
3. Loads the HTML into `InAppWebView`

**Controls Row:**
- ▶ Play / ⏹ Stop button
- Speed selector (Slow / Normal / Fast)
- Time slider (disabled while playing)
- Date label display (Space Mono, blue)
- Point cap slider: 3000–50000, default 16000

**Globe Section:**
- Plotly `Scattergeo` with `projection_type: "orthographic"`
- Marker: square symbols, size from grid spacing, color = value, colorscale from settings
- Background: `#0a0e1a`
- Ocean: `#0d1b2e`, Land: `#1c2a1c`, Lakes: `#0d1b2e`
- Countries: `rgba(160,190,220,0.5)` width 0.6
- Coastlines: `rgba(160,200,240,0.7)` width 0.9
- Colorbar with variable + units
- Min/Mid/Max legend strip below globe

**3D Terrain Surface Section** (below globe):
- Controls: Vertical exaggeration slider (0.1–5.0) | Contour lines checkbox | Wireframe checkbox
- Plotly `Surface` trace
- Scene: dark grid, dark background
- Camera: `eye: {x:1.5, y:1.5, z:0.9}`
- Caption: "Drag to rotate · Scroll to zoom · Double-click to reset"

**Animation Loop:** Same auto-advance logic as Map Atlas tab.

---

### 7.11 Tab 7 — Dataset Intel (Metadata)
**Source:** lines 2574–2624

**Layout (two columns top):**

Left column — **Global Attributes Table:**
- If attributes exist: scrollable table (Attribute | Value, truncated to 120 chars)
- If none: info message

Right column — **Variables Table:**
- Columns: Variable | Long name | Units | Dims | Shape | dtype

**Bottom — Coordinates Table (full width):**
- Columns: Coordinate | Size | Min | Max | dtype

**Expandable Section: "🔍 Raw xarray repr"**
- Monospace code block showing full dataset string representation

---

## 8. State Management Specification (Riverpod)

```
AppState
├── viewMode: ViewMode { student, researcher }
├── viewGatePassed: bool
├── sessionId: String?
├── uploadedDatasets: Map<String, DatasetSummary>
├── activeDataset: String?
├── selectedVariable: String?
├── settings:
│   ├── anomalyThreshold: double
│   ├── colorscale: String
│   └── showGrid: bool
├── timeFilter:
│   ├── enabled: bool
│   ├── startIdx: int
│   └── endIdx: int
├── mapAtlasState:
│   ├── currentFrame: int
│   ├── isPlaying: bool
│   ├── animSpeed: AnimSpeed { slow, normal, fast }
│   ├── heatmapData: HeatmapData?
│   ├── clickedLat: double?
│   └── clickedLon: double?
├── timeStudioState:
│   ├── aggregation: AggMethod
│   ├── rollingWindow: int
│   └── timeSeriesData: TimeSeriesData?
├── mlInsightsState:
│   ├── activeSubTab: int
│   ├── eventThreshold: double
│   ├── spellLength: int
│   ├── forecastSteps: int
│   ├── eventsData: EventsData?
│   └── modelsData: ModelsData?
├── compareLabState:
│   ├── mode: CompareMode { twoDatasets, twoTimesteps }
│   ├── datasetA: String
│   ├── datasetB: String
│   ├── timeIdxA: int
│   ├── timeIdxB: int
│   └── compareData: CompareData?
├── storyState:
│   ├── currentChapter: int
│   └── storyData: StoryData?
└── globeState:
    ├── currentFrame: int
    ├── isPlaying: bool
    ├── pointCap: int
    ├── zExaggeration: double
    ├── showContour: bool
    ├── wireframe: bool
    └── globeData: GlobeData?
```

---

## 9. Chart Rendering Strategy

### 9.1 Heatmap (Map Atlas, Comparison, Story spatial chapters)
Use `CustomPainter` to render the 2D grid:
```dart
// Receive lats[], lons[], values[][] from API
// Map value → color using the selected colorscale
// Draw rectangles proportional to grid spacing
// On tap: compute nearest lat/lon from tap offset
```
For colorscales, implement a `ColormapMapper` class that takes a normalized value (0–1) and returns a `Color`. Implement: `RdYlBu_r`, `Viridis`, `Plasma`, `Thermal`, `Jet`, `Turbo`, `Cividis`, `Inferno`, `Magma`, `RdBu_r`.

### 9.2 Line Charts / Time Series
Use `fl_chart`'s `LineChart`:
- Multi-trace: historical, rolling, trend, forecast, CI band
- Dark theme: `gridData` with `#1e2d45`, `borderData` off
- `LineTouchData` for hover tooltips
- Anomaly markers: custom `FlDotData` with `CirclePainter`

### 9.3 Bar Charts (Seasonal, Residuals, Z-scores)
Use `fl_chart`'s `BarChart`. Color each bar individually using `BarChartRodData.color`.

### 9.4 Globe + 3D Terrain
Render via `InAppWebView` loading local Plotly HTML. Template:
```html
<!DOCTYPE html>
<html>
<head>
  <script src="https://cdn.plot.ly/plotly-latest.min.js"></script>
  <style>body{margin:0;background:#0a0e1a;}</style>
</head>
<body>
  <div id="globe" style="width:100%;height:50vh;"></div>
  <div id="terrain" style="width:100%;height:50vh;"></div>
  <script>
    const data = JSON_DATA_INJECTED_HERE;
    Plotly.newPlot('globe', data.globe_traces, data.globe_layout);
    Plotly.newPlot('terrain', data.terrain_traces, data.terrain_layout);
  </script>
</body>
</html>
```
Flutter injects JSON data via `evaluateJavascript()` when data updates.

---

## 10. User Experience Flows

### 10.1 First Launch
1. Show View Gate screen
2. User selects Student or Researcher → taps "Proceed"
3. Navigate to Upload screen (landing state)
4. Show hero banner + 6 feature cards + sample download links

### 10.2 File Upload Flow
1. User taps Upload → `file_picker` opens
2. User selects 1+ `.nc` files
3. Show upload progress spinner
4. `POST /api/upload` → receive session_id + metadata
5. Navigate to Dashboard
6. Pre-fetch heatmap for frame 0 of selected variable

### 10.3 Animation Flow (Map Atlas / 3D Orbit)
1. User taps ▶ Play
2. Disable time slider
3. Loop: fetch next frame data → render → wait delay → increment frame
4. On last frame: stop playing, stay on last frame, re-enable slider
5. User can also drag slider manually to jump to any frame

### 10.4 Story Mode Flow
1. Pre-fetch all story data on tab open → show loading
2. Display Chapter 1 with chart
3. User taps Next / Previous to navigate chapters
4. Each chapter renders its specific chart type
5. Chapters 4–9 show event-specific spatial maps

---

## 11. Error States

| Scenario | Handling |
|---|---|
| Upload fails (unsupported format) | Error card: "Could not open 'filename': {error}" |
| No lat/lon detected | Warning: "Could not detect latitude/longitude coordinates." |
| No time dimension | Info: "No time dimension found in this variable." |
| No common variables (Compare Mode) | Warning: "No common variables found between the two datasets." |
| API timeout | Retry button + error message |
| Empty variables list | Warning: "No data variables found in this dataset." |
| Diff map shape mismatch | Warning: "Grids differ in shape (A vs B). Cannot compute difference map directly." |

---

## 12. Responsive Layout

| Breakpoint | Layout |
|---|---|
| Mobile (< 600px) | Bottom tab bar, collapsible drawer sidebar, single-column |
| Tablet (600–1200px) | Bottom tab bar, persistent left rail (80px icons) |
| Desktop (> 1200px) | Full sidebar (240px), top tab bar, multi-column layouts |

Two-column layouts in source (Map Atlas local analysis, Comparison side-by-side, Story spatial chapters) become single-column stacked on mobile.

---

## 13. Animations

From app.py CSS (lines 191–196, 320–327):
- **riseIn**: All cards and charts animate in — `opacity 0→1, translateY 8px→0, scale 0.99→1` over 420ms cubic-bezier(0.22, 0.61, 0.36, 1)
- **pulse**: Hero's radial glow — scale and opacity oscillate every 6.8s
- **drift**: Background gradient drifts — translateY 0→-16px over 16s
- **sheen**: Hero card light sweep — translateX(-120%)→(120%) every 7s

Implement in Flutter using `AnimationController` + `TweenAnimationBuilder`. The riseIn effect should apply to every major widget as it mounts.

---

## 14. Sample NetCDF Download Links

Hardcoded list from lines 643–654. Implement as tappable cards in sidebar:

| Label | Filename | Size | URL |
|---|---|---|---|
| 🌡️ Air Temp (NCEP) | air.mon.mean.nc | ~30 MB | `https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/surface/air.mon.mean.nc` |
| 🌊 Sea Surface Temp | sst.mnmean.nc | ~30 MB | `https://downloads.psl.noaa.gov/Datasets/noaa.ersst.v5/sst.mnmean.nc` |
| 🌧️ Precipitation | precip.mon.mean.nc | ~10 MB | `https://downloads.psl.noaa.gov/Datasets/cmap/enh/precip.mon.mean.nc` |
| 💨 U-Wind 850hPa | uwnd.mon.mean.nc | ~25 MB | `https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/pressure/uwnd.mon.mean.nc` |
| 📊 Xarray example | air_temperature.nc | ~2 MB | `https://github.com/pydata/xarray/raw/main/ci/requirements/air_temperature.nc` |

Tapping opens URL in external browser via `url_launcher`.

---

## 15. Flutter Project Structure

```
lib/
├── main.dart
├── app.dart                    # MaterialApp + GoRouter setup
├── theme/
│   ├── app_colors.dart
│   ├── app_typography.dart
│   └── app_theme.dart
├── models/
│   ├── dataset_summary.dart
│   ├── heatmap_data.dart
│   ├── time_series_data.dart
│   ├── events_data.dart
│   ├── models_data.dart
│   ├── compare_data.dart
│   ├── story_data.dart
│   └── globe_data.dart
├── providers/
│   ├── app_state_provider.dart
│   ├── dataset_provider.dart
│   ├── heatmap_provider.dart
│   ├── timeseries_provider.dart
│   ├── ml_provider.dart
│   ├── compare_provider.dart
│   ├── story_provider.dart
│   └── globe_provider.dart
├── services/
│   ├── api_service.dart        # Dio-based HTTP client
│   └── file_service.dart
├── screens/
│   ├── view_gate_screen.dart
│   ├── upload_screen.dart
│   └── dashboard_screen.dart
├── tabs/
│   ├── map_atlas_tab.dart
│   ├── time_studio_tab.dart
│   ├── ml_insights_tab.dart
│   │   ├── event_detector_subtab.dart
│   │   ├── insight_layer_subtab.dart
│   │   └── model_comparison_subtab.dart
│   ├── compare_lab_tab.dart
│   ├── story_mode_tab.dart
│   ├── globe_orbit_tab.dart
│   └── dataset_intel_tab.dart
├── widgets/
│   ├── app_scaffold.dart       # Sidebar + main area wrapper
│   ├── sidebar_drawer.dart
│   ├── hero_banner.dart
│   ├── metric_card.dart
│   ├── feature_card.dart
│   ├── badge_pill.dart
│   ├── insight_box.dart
│   ├── heatmap_painter.dart    # CustomPainter for 2D heatmap
│   ├── colormap_mapper.dart    # All colormaps
│   ├── time_series_chart.dart  # fl_chart wrapper
│   ├── bar_chart_widget.dart
│   ├── globe_webview.dart      # InAppWebView + Plotly
│   ├── sample_file_card.dart
│   └── loading_overlay.dart
└── utils/
    ├── colorscales.dart
    ├── date_formatter.dart
    └── constants.dart
```

---

## 16. Backend Project Structure

```
backend/
├── main.py                     # FastAPI app + CORS
├── routers/
│   ├── upload.py               # POST /api/upload
│   ├── heatmap.py              # POST /api/heatmap
│   ├── timeseries.py           # POST /api/timeseries
│   ├── ml.py                   # POST /api/ml_events, ml_insight, ml_models
│   ├── compare.py              # POST /api/compare
│   ├── story.py                # POST /api/story
│   └── globe.py                # POST /api/globe
├── services/
│   ├── netcdf_service.py       # load_netcdf(), detect_lat_lon(), etc.
│   ├── analysis_service.py     # anomaly_detection(), trend_analysis()
│   └── ml_service.py           # All ML models
├── models/
│   └── schemas.py              # Pydantic request/response models
├── session_store.py            # In-memory session: Dict[str, Dict[str, xr.Dataset]]
└── requirements.txt
    # fastapi, uvicorn, xarray, numpy, pandas, scipy, scikit-learn, netcdf4, h5netcdf
```

---

## 17. Critical Implementation Notes for Agent

1. **NetCDF parsing is Python-only.** Never attempt to parse NetCDF in Dart/Flutter. All data processing happens in FastAPI. Flutter only renders the pre-computed JSON.

2. **Session management:** The backend must hold loaded `xr.Dataset` objects in memory per session (dict keyed by session_id). Use an LRU cache or TTL eviction to avoid memory leaks. Sessions expire after 2 hours of inactivity.

3. **Heatmap performance:** For large grids (e.g., 73×144 = 10,512 cells), `CustomPainter` with `canvas.drawRect()` is sufficient. For grids > 50,000 cells, consider downsampling on the backend before sending JSON.

4. **Globe animation:** Plotly re-render in WebView is slow. For smooth animation, pre-fetch 3–5 frames ahead and buffer them. Inject new data via `evaluateJavascript("Plotly.restyle('globe', {marker: {color: [new_values]}}, [0])")` for smoother updates than full re-render.

5. **Color scale fidelity:** The original app uses Plotly's built-in colorscales. Implement matching colormap lookups in Dart by copying the exact RGB stop tables from Plotly's source.

6. **Click-to-Analyze:** On `CustomPainter` heatmap tap, convert `Offset` to `(lat_idx, lon_idx)` by: `lat_idx = (tap.dy / height * lat_count).floor()`, similarly for lon. Then use `lats[lat_idx]` and `lons[lon_idx]` as the point coordinates. Pass these as request params to `/api/timeseries`.

7. **View mode propagation:** The Student/Researcher mode affects: slider ranges, colorscale options, tab labels, workflow hint text. Pass it in all API requests so the backend can apply view-appropriate defaults (though the current backend logic doesn't need to differentiate — this is purely a UI concern).

8. **Time filter:** When enabled, all tabs use filtered data. The `time_start_idx` and `time_end_idx` must be passed to every API call. This is global state.

9. **Multiple datasets:** The app supports uploading multiple NetCDF files simultaneously. The active dataset is selected via the dropdown. The Compare Lab tab requires at least 2 loaded datasets.

10. **Coordinate detection heuristics** (from lines 431–440): Try these lat names: `lat, latitude, LAT, LATITUDE, y`. Try these lon names: `lon, longitude, LON, LONGITUDE, x`. Try these time names: `time, TIME, t`. Implement this exact heuristic in the backend `detect_lat_lon()` and `detect_time()` functions.

---

## 18. Acceptance Criteria

The Flutter app is complete when:

- [ ] View Gate screen renders correctly with hero + two mode cards
- [ ] Student and Researcher modes produce different sidebar controls, slider ranges, and tab labels
- [ ] NetCDF upload works for all 5 sample files via `file_picker`
- [ ] All 5 dataset overview metrics display correctly
- [ ] Map Atlas heatmap renders with correct colorscale and lat/lon axes
- [ ] Map Atlas animation plays through all time steps and stops at end
- [ ] Tap on heatmap shows local climate analysis with time series + forecast
- [ ] Time Studio shows multi-trace chart (raw + rolling + trend + anomalies)
- [ ] Time Studio seasonal bar chart appears when time steps ≥ 24
- [ ] ML Insights Event Detector shows timeline with color-coded event markers and scrollable table
- [ ] ML Insights Model Comparison shows RMSE bar chart, forecast chart, residuals chart, and winner card
- [ ] Compare Lab Mode A requires 2 datasets and shows side-by-side heatmaps + difference map + histograms
- [ ] Compare Lab Mode B works with a single dataset and two timestep sliders
- [ ] Story Mode navigates through all chapters (typically 10–12) with correct chart for each
- [ ] 3D Orbit globe renders via Plotly WebView and responds to time slider + play animation
- [ ] 3D Terrain surface renders with exaggeration/contour/wireframe controls
- [ ] Dataset Intel shows all three tables (global attrs, variables, coordinates) + raw repr
- [ ] Sidebar time range filter applies to all tabs
- [ ] All animations (riseIn, pulse, drift) are present
- [ ] App works on iOS, Android, and Desktop without layout breakage
- [ ] Dark theme matches the original `#050814` → `#0B1021` gradient background

---

*End of PRD. This document is complete and self-contained for AI agent implementation.*
