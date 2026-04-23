# PyClima Explorer+

Flutter + FastAPI migration of the original `app.py` climate analytics app.

## Structure

- `app.py`: original Streamlit reference implementation
- `PyClima_Flutter_PRD.md`: migration/product spec
- `backend/`: FastAPI backend for NetCDF loading and climate analysis
- `Mob_APK/pyclima_flutter/`: Flutter Android client

## Backend setup

From the repo root:

```powershell
.\backend\setup_backend.ps1
.\backend\start_backend.ps1
```

The backend serves on `http://127.0.0.1:8000` by default, with API routes under `/api`.

## Flutter app

Project path:

```text
Mob_APK/pyclima_flutter
```

Install dependencies:

```powershell
cd .\Mob_APK\pyclima_flutter
flutter pub get
```

Run on Android emulator/device:

```powershell
flutter run
```

The app defaults to:

- Android emulator API URL: `http://10.0.2.2:8000/api`
- Desktop/local API URL: `http://localhost:8000/api`

You can change the API base URL from the upload screen or the dashboard sidebar.

## APK build

Debug APK:

```powershell
cd .\Mob_APK\pyclima_flutter
flutter build apk --debug
```

Output:

```text
Mob_APK/pyclima_flutter/build/app/outputs/flutter-apk/app-debug.apk
```

## Verification completed

- Backend venv created and dependencies installed locally
- `python -m py_compile backend/main.py`
- `flutter analyze`
- `flutter build apk --debug`
- Backend API smoke test executed against a synthetic NetCDF dataset
