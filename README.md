# 🌍 PyClima Explorer+

> **Climate Intelligence, Reimagined** — Transform raw NetCDF signals into decision-ready climate intelligence.

A cross-platform climate data analytics platform built with **Flutter** (mobile) and **FastAPI** (backend). Upload NetCDF climate files and explore them through interactive 2D heatmaps, temporal trend analysis, ML-powered event detection, comparison workflows, guided story narratives, and immersive 3D globe visualisations.

---

## 🏗️ Architecture

```
┌──────────────────────────────────────────────┐
│              Flutter App (Mobile)             │
│   GoRouter · Riverpod · fl_chart · WebView   │
└────────────────────┬─────────────────────────┘
                     │ REST API (JSON)
┌────────────────────▼─────────────────────────┐
│           FastAPI Backend (Render)            │
│   xarray · numpy · scipy · scikit-learn      │
└──────────────────────────────────────────────┘
```

## 📂 Repository Structure

```
├── backend/              # FastAPI backend (Python)
│   ├── main.py           # All API endpoints
│   ├── requirements.txt  # Python dependencies
│   ├── Procfile           # Render start command
│   └── runtime.txt       # Python version for Render
├── Mob_APK/
│   └── pyclima_flutter/  # Flutter Android client
│       └── lib/
│           ├── main.dart
│           ├── app.dart
│           ├── models/
│           ├── screens/
│           ├── services/
│           ├── state/
│           ├── theme/
│           └── widgets/
├── docs/
│   └── PRD.md            # Product requirements document
├── legacy/
│   └── app.py            # Original Streamlit reference
└── README.md
```

## 🚀 Backend Deployment (Render)

The backend is deployed on [Render](https://render.com) as a **Web Service**.

| Setting           | Value                                         |
| ----------------- | --------------------------------------------- |
| **Root Directory** | `backend`                                    |
| **Build Command** | `pip install -r requirements.txt`             |
| **Start Command** | `uvicorn main:app --host 0.0.0.0 --port $PORT`|
| **Runtime**        | Python 3.12                                  |

### Local Development

```bash
cd backend
python -m venv .venv
.venv/Scripts/activate      # Windows
# source .venv/bin/activate  # macOS/Linux
pip install -r requirements.txt
uvicorn main:app --host 127.0.0.1 --port 8000
```

The API serves on `http://127.0.0.1:8000` with all routes under `/api`.

### Health Check

```
GET /api/health → {"status": "ok"}
```

## 📱 Flutter App

### Setup

```bash
cd Mob_APK/pyclima_flutter
flutter pub get
```

### Run

```bash
flutter run
```

### API URL Configuration

| Build Mode | Default API URL                              |
| ---------- | -------------------------------------------- |
| Debug      | `http://10.0.2.2:8000/api` (emulator)        |
| Release    | `https://pyclimaapp.onrender.com/api` (live) |

You can override the API base URL from the Upload Screen or the Dashboard sidebar at runtime.

### Build APK

```bash
flutter build apk --debug
# Output: build/app/outputs/flutter-apk/app-debug.apk
```

## ✨ Features

| Tab             | Description                                                    |
| --------------- | -------------------------------------------------------------- |
| 🗺️ Map Atlas    | Animated spatial heatmaps with click-to-analyze                |
| 📈 Time Studio  | Temporal trend analysis with rolling averages & anomalies      |
| 🤖 ML Insights  | Event detection, statistical summaries, forecast models        |
| ⚖️ Compare Lab  | Side-by-side dataset or timestep comparison                    |
| 📖 Story Mode   | Guided climate narrative from anomalies and forecasts          |
| 🌐 3D Orbit     | Interactive globe and terrain visualisations                   |
| 📊 Dataset Intel | Full metadata explorer for loaded NetCDF files                |

## 🧑‍💻 Team Algorythms

- **Vivek Patnaik**
- **Ritesh Kumar Gouda**
- **Anurag Panigrahi**

---

*Built with FastAPI · Flutter · xarray · scikit-learn*
