from __future__ import annotations

import os
import tempfile
import uuid
from dataclasses import dataclass, field
from datetime import datetime, timedelta, timezone
from typing import Any

import numpy as np
import pandas as pd
import xarray as xr
from fastapi import FastAPI, File, HTTPException, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_squared_error
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import PolynomialFeatures


app = FastAPI(
    title="PyClima Explorer+ API",
    version="1.0.0",
    description="FastAPI backend for the Flutter migration of the PyClima Streamlit app.",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


SESSION_TTL = timedelta(hours=2)
LAT_CANDIDATES = ["lat", "latitude", "LAT", "LATITUDE", "y"]
LON_CANDIDATES = ["lon", "longitude", "LON", "LONGITUDE", "x"]
TIME_CANDIDATES = ["time", "TIME", "t"]


@dataclass
class SessionRecord:
    datasets: dict[str, xr.Dataset] = field(default_factory=dict)
    last_accessed: datetime = field(
        default_factory=lambda: datetime.now(timezone.utc)
    )

    def touch(self) -> None:
        self.last_accessed = datetime.now(timezone.utc)


SESSIONS: dict[str, SessionRecord] = {}


class SessionDatasetRequest(BaseModel):
    session_id: str
    filename: str
    variable: str
    time_start_idx: int = 0
    time_end_idx: int | None = None


class HeatmapRequest(SessionDatasetRequest):
    time_index: int = 0


class TimeSeriesRequest(SessionDatasetRequest):
    aggregation: str = "mean"
    rolling_window: int = 1
    anomaly_threshold: float = 2.0
    lat: float | None = None
    lon: float | None = None


class MlEventsRequest(SessionDatasetRequest):
    anomaly_threshold: float = 2.0
    spell_length: int = 3


class MlModelsRequest(SessionDatasetRequest):
    forecast_steps: int = 24


class CompareRequest(BaseModel):
    session_id: str
    variable: str
    filename_a: str | None = None
    filename_b: str | None = None
    filename: str | None = None
    time_index_a: int | None = None
    time_index_b: int | None = None
    time_start_idx: int = 0
    time_end_idx: int | None = None


class StoryRequest(SessionDatasetRequest):
    anomaly_threshold: float = 2.0


class GlobeRequest(SessionDatasetRequest):
    time_index: int = 0
    point_cap: int = 16000
    terrain_max_pts: int = 80


def cleanup_sessions() -> None:
    now = datetime.now(timezone.utc)
    expired = [
        session_id
        for session_id, session in SESSIONS.items()
        if now - session.last_accessed > SESSION_TTL
    ]
    for session_id in expired:
        close_session(session_id)


def close_session(session_id: str) -> None:
    session = SESSIONS.pop(session_id, None)
    if not session:
        return
    for dataset in session.datasets.values():
        try:
            dataset.close()
        except Exception:
            pass


def get_session(session_id: str) -> SessionRecord:
    cleanup_sessions()
    session = SESSIONS.get(session_id)
    if session is None:
        raise HTTPException(status_code=404, detail="Session not found.")
    session.touch()
    return session


def get_dataset(session_id: str, filename: str) -> xr.Dataset:
    session = get_session(session_id)
    dataset = session.datasets.get(filename)
    if dataset is None:
        raise HTTPException(status_code=404, detail=f"Dataset '{filename}' not found.")
    return dataset


def load_netcdf(file_bytes: bytes, filename: str) -> xr.Dataset:
    suffix = os.path.splitext(filename)[-1] or ".nc"
    tmp = tempfile.NamedTemporaryFile(suffix=suffix, delete=False)
    tmp_path = tmp.name
    try:
        tmp.write(file_bytes)
        tmp.close()
        last_error: Exception | None = None
        attempts = [
            (engine, decode_times)
            for engine in ["scipy", "netcdf4", "h5netcdf"]
            for decode_times in [True, False]
        ]
        for engine, decode_times in attempts:
            try:
                open_kwargs: dict[str, Any] = {
                    "engine": engine,
                    "decode_times": decode_times,
                }
                if not decode_times:
                    open_kwargs["mask_and_scale"] = True
                with xr.open_dataset(tmp_path, **open_kwargs) as ds:
                    if not decode_times:
                        for coord in list(ds.coords):
                            try:
                                ds[coord] = ds[coord].astype("float64")
                            except Exception:
                                pass
                    ds.load()
                    return ds.copy(deep=True)
            except Exception as exc:
                last_error = exc
                continue
        raise ValueError(
            f"Could not open '{filename}' with any engine or time strategy. "
            f"Last error: {last_error}"
        )
    finally:
        try:
            os.unlink(tmp_path)
        except OSError:
            pass


def list_climate_vars(ds: xr.Dataset) -> list[str]:
    skip = {"time_bnds", "lat_bnds", "lon_bnds", "area"}
    return [variable for variable in ds.data_vars if variable not in skip]


def detect_lat_lon(ds: xr.Dataset) -> tuple[str | None, str | None]:
    lat = next((candidate for candidate in LAT_CANDIDATES if candidate in ds.coords), None)
    lon = next((candidate for candidate in LON_CANDIDATES if candidate in ds.coords), None)
    return lat, lon


def detect_time(ds: xr.Dataset) -> str | None:
    return next((candidate for candidate in TIME_CANDIDATES if candidate in ds.coords), None)


def slice_dataset_time(ds_in: xr.Dataset, start_idx: int, end_idx: int | None) -> xr.Dataset:
    time_dim = detect_time(ds_in)
    if not time_dim or time_dim not in ds_in.coords:
        return ds_in
    total = len(ds_in[time_dim])
    if total <= 1:
        return ds_in
    start = max(0, min(int(start_idx), total - 1))
    final_end = total - 1 if end_idx is None else max(start, min(int(end_idx), total - 1))
    return ds_in.isel({time_dim: slice(start, final_end + 1)})


def get_2d_slice(da: xr.DataArray, lat_dim: str, lon_dim: str) -> xr.DataArray:
    dims_to_average = [dim for dim in da.dims if dim not in (lat_dim, lon_dim)]
    if dims_to_average:
        da = da.mean(dim=dims_to_average)
    return da


def anomaly_detection(series: np.ndarray, threshold: float = 2.0) -> np.ndarray:
    mean = np.nanmean(series)
    std = np.nanstd(series)
    if not np.isfinite(std) or std == 0:
        return np.zeros_like(series, dtype=bool)
    z_scores = np.abs((series - mean) / std)
    return z_scores > threshold


def trend_analysis(series: np.ndarray) -> tuple[float, float]:
    x = np.arange(len(series))
    mask = ~np.isnan(series)
    if mask.sum() < 2:
        return 0.0, float(series[mask][0]) if mask.sum() else 0.0
    slope, intercept = np.polyfit(x[mask], series[mask], 1)
    return float(slope), float(intercept)


def aggregate_time_series(da: xr.DataArray, aggregation: str) -> np.ndarray:
    time_dim = detect_time(da.to_dataset(name="tmp"))
    if time_dim and time_dim in da.dims:
        spatial_dims = [dim for dim in da.dims if dim != time_dim]
        if not spatial_dims:
            return np.asarray(da.values, dtype=float)
        agg = aggregation.lower()
        if agg == "max":
            values = da.max(dim=spatial_dims).values
        elif agg == "min":
            values = da.min(dim=spatial_dims).values
        elif agg == "std":
            values = da.std(dim=spatial_dims).values
        else:
            values = da.mean(dim=spatial_dims).values
        return np.asarray(values, dtype=float)
    return np.asarray(da.values, dtype=float).reshape(-1)


def safe_time_labels(values: Any) -> list[str]:
    labels: list[str] = []
    for index, value in enumerate(np.asarray(values)):
        try:
            labels.append(str(pd.Timestamp(value).date()))
            continue
        except Exception:
            pass
        try:
            parsed = pd.to_datetime(str(value))
            labels.append(str(parsed.date()))
            continue
        except Exception:
            pass
        labels.append(f"Step {index}")
    return labels


def to_float(value: Any) -> float | None:
    try:
        if value is None:
            return None
        number = float(value)
        if np.isnan(number) or np.isinf(number):
            return None
        return number
    except Exception:
        return None


def to_float_list(values: Any) -> list[float | None]:
    array = np.asarray(values, dtype=float).reshape(-1)
    return [to_float(item) for item in array]


def to_float_matrix(values: Any) -> list[list[float | None]]:
    array = np.asarray(values, dtype=float)
    if array.ndim == 1:
        return [to_float_list(array)]
    return [[to_float(item) for item in row] for row in array]


def sampled_range(
    da: xr.DataArray,
    lat_dim: str | None,
    lon_dim: str | None,
    time_dim: str | None,
) -> tuple[float, float]:
    if lat_dim is None or lon_dim is None:
        data = np.asarray(da.values, dtype=float).reshape(-1)
        valid = data[~np.isnan(data)]
        if valid.size == 0:
            return 0.0, 1.0
        return float(np.nanpercentile(valid, 2)), float(np.nanpercentile(valid, 98))
    if time_dim and time_dim in da.dims and len(da[time_dim]) > 1:
        indices = np.linspace(0, len(da[time_dim]) - 1, min(len(da[time_dim]), 10), dtype=int)
        samples: list[np.ndarray] = []
        for index in indices:
            frame = get_2d_slice(da.isel({time_dim: int(index)}), lat_dim, lon_dim)
            valid = frame.values.astype(float).reshape(-1)
            samples.append(valid[~np.isnan(valid)])
        combined = np.concatenate([sample for sample in samples if sample.size], dtype=float)
    else:
        frame = get_2d_slice(da, lat_dim, lon_dim)
        combined = frame.values.astype(float).reshape(-1)
        combined = combined[~np.isnan(combined)]
    if combined.size == 0:
        return 0.0, 1.0
    return float(np.nanpercentile(combined, 2)), float(np.nanpercentile(combined, 98))


def coord_summary(coord: xr.DataArray) -> dict[str, Any]:
    values = np.asarray(coord.values)
    first = values[0] if values.size else None
    last = values[-1] if values.size else None
    min_value = to_float(first)
    max_value = to_float(last)
    if min_value is None or max_value is None:
        min_value = None
        max_value = None
    return {
        "name": coord.name,
        "size": int(coord.size),
        "min": min_value if min_value is not None else str(first) if first is not None else None,
        "max": max_value if max_value is not None else str(last) if last is not None else None,
        "dtype": str(coord.dtype),
    }


def dataset_summary(filename: str, ds: xr.Dataset) -> dict[str, Any]:
    variables = list_climate_vars(ds)
    lat_dim, lon_dim = detect_lat_lon(ds)
    time_dim = detect_time(ds)
    time_labels = safe_time_labels(ds[time_dim].values) if time_dim and time_dim in ds.coords else []
    return {
        "filename": filename,
        "variables": variables,
        "lat_dim": lat_dim,
        "lon_dim": lon_dim,
        "time_dim": time_dim,
        "time_steps": int(len(ds[time_dim])) if time_dim and time_dim in ds.coords else 0,
        "lat_count": int(len(ds[lat_dim])) if lat_dim else 0,
        "lon_count": int(len(ds[lon_dim])) if lon_dim else 0,
        "size_mb": float(sum(ds[var].nbytes for var in variables) / 1e6),
        "time_labels": time_labels,
        "global_attrs": {key: str(value) for key, value in dict(ds.attrs).items()},
        "variables_detail": [
            {
                "name": variable,
                "long_name": str(ds[variable].attrs.get("long_name", variable)),
                "units": str(ds[variable].attrs.get("units", "")),
                "dims": list(ds[variable].dims),
                "shape": list(ds[variable].shape),
                "dtype": str(ds[variable].dtype),
            }
            for variable in variables
        ],
        "coordinates": [coord_summary(ds[coord_name]) for coord_name in ds.coords],
    }


def get_active_array(
    request: SessionDatasetRequest,
) -> tuple[xr.Dataset, xr.DataArray, str | None, str | None, str | None]:
    ds_raw = get_dataset(request.session_id, request.filename)
    ds = slice_dataset_time(ds_raw, request.time_start_idx, request.time_end_idx)
    if request.variable not in ds.data_vars:
        raise HTTPException(
            status_code=404,
            detail=f"Variable '{request.variable}' not found in '{request.filename}'.",
        )
    lat_dim, lon_dim = detect_lat_lon(ds)
    time_dim = detect_time(ds)
    return ds, ds[request.variable], lat_dim, lon_dim, time_dim


def build_point_series(
    da: xr.DataArray,
    lat_dim: str,
    lon_dim: str,
    lat: float,
    lon: float,
) -> tuple[np.ndarray, float, float]:
    point = da.sel({lat_dim: lat, lon_dim: lon}, method="nearest")
    actual_lat = float(point[lat_dim].values)
    actual_lon = float(point[lon_dim].values)
    values = np.asarray(point.values, dtype=float).reshape(-1)
    return values, actual_lat, actual_lon


def interpolate_nans(series: np.ndarray) -> np.ndarray:
    cleaned = series.astype(float).copy()
    nan_mask = np.isnan(cleaned)
    if nan_mask.any():
        valid = np.where(~nan_mask)[0]
        if valid.size == 0:
            return np.zeros_like(cleaned)
        cleaned[nan_mask] = np.interp(np.where(nan_mask)[0], valid, cleaned[valid])
    return cleaned


def moving_average_predictions(
    train: np.ndarray,
    test: np.ndarray,
    forecast_steps: int,
    window: int = 12,
) -> tuple[np.ndarray, np.ndarray]:
    history = train.astype(float).tolist()
    test_predictions: list[float] = []
    for actual in test.astype(float):
        window_values = history[-min(window, len(history)) :]
        prediction = float(np.mean(window_values))
        test_predictions.append(prediction)
        history.append(float(actual))
    forecasts: list[float] = []
    for _ in range(forecast_steps):
        window_values = history[-min(window, len(history)) :]
        prediction = float(np.mean(window_values))
        forecasts.append(prediction)
        history.append(prediction)
    return np.asarray(test_predictions, dtype=float), np.asarray(forecasts, dtype=float)


def exponential_smoothing_predictions(
    train: np.ndarray,
    test: np.ndarray,
    forecast_steps: int,
    alpha: float = 0.35,
) -> tuple[np.ndarray, np.ndarray]:
    level = float(train[0]) if len(train) else 0.0
    for value in train[1:]:
        level = alpha * float(value) + (1 - alpha) * level
    test_predictions: list[float] = []
    for actual in test.astype(float):
        test_predictions.append(level)
        level = alpha * float(actual) + (1 - alpha) * level
    forecasts = np.asarray([level] * forecast_steps, dtype=float)
    return np.asarray(test_predictions, dtype=float), forecasts


def histogram(values: np.ndarray, bins: int = 24) -> dict[str, list[float | None]]:
    clean = values[~np.isnan(values)]
    if clean.size == 0:
        return {"bins": [], "counts": []}
    counts, edges = np.histogram(clean, bins=bins)
    centers = (edges[:-1] + edges[1:]) / 2
    return {
        "bins": [float(value) for value in centers.tolist()],
        "counts": [float(value) for value in counts.tolist()],
    }


@app.get("/api/health")
def health() -> dict[str, str]:
    cleanup_sessions()
    return {"status": "ok"}


@app.post("/api/upload")
async def upload(files: list[UploadFile] = File(...)) -> dict[str, Any]:
    cleanup_sessions()
    if not files:
        raise HTTPException(status_code=400, detail="No files uploaded.")
    session_id = str(uuid.uuid4())
    session = SessionRecord()
    summaries: list[dict[str, Any]] = []
    for file in files:
        content = await file.read()
        try:
            dataset = load_netcdf(content, file.filename)
        except Exception as exc:
            raise HTTPException(status_code=400, detail=str(exc)) from exc
        session.datasets[file.filename] = dataset
        summaries.append(dataset_summary(file.filename, dataset))
    SESSIONS[session_id] = session
    return {"session_id": session_id, "datasets": summaries}


@app.post("/api/heatmap")
def heatmap(request: HeatmapRequest) -> dict[str, Any]:
    ds, da, lat_dim, lon_dim, time_dim = get_active_array(request)
    if lat_dim is None or lon_dim is None:
        raise HTTPException(status_code=400, detail="Could not detect latitude/longitude coordinates.")
    if time_dim and time_dim in da.dims and len(ds[time_dim]) > 0:
        index = max(0, min(int(request.time_index), len(ds[time_dim]) - 1))
        frame = get_2d_slice(da.isel({time_dim: index}), lat_dim, lon_dim)
        date_label = safe_time_labels(ds[time_dim].values)[index]
    else:
        frame = get_2d_slice(da, lat_dim, lon_dim)
        date_label = "No time dimension"
    vmin, vmax = sampled_range(da, lat_dim, lon_dim, time_dim)
    return {
        "lats": to_float_list(ds[lat_dim].values),
        "lons": to_float_list(ds[lon_dim].values),
        "values": to_float_matrix(frame.values),
        "vmin": vmin,
        "vmax": vmax,
        "units": str(da.attrs.get("units", "")),
        "date_label": date_label,
        "lat_count": int(len(ds[lat_dim])),
        "lon_count": int(len(ds[lon_dim])),
    }


@app.post("/api/timeseries")
def timeseries(request: TimeSeriesRequest) -> dict[str, Any]:
    ds, da, lat_dim, lon_dim, time_dim = get_active_array(request)
    actual_lat = None
    actual_lon = None
    if request.lat is not None and request.lon is not None:
        if lat_dim is None or lon_dim is None:
            raise HTTPException(status_code=400, detail="Could not detect latitude/longitude coordinates.")
        ts_values, actual_lat, actual_lon = build_point_series(
            da,
            lat_dim,
            lon_dim,
            request.lat,
            request.lon,
        )
    else:
        ts_values = aggregate_time_series(da, request.aggregation)
    if time_dim and time_dim in ds.coords and len(ds[time_dim]) == len(ts_values):
        time_labels = safe_time_labels(ds[time_dim].values)
    else:
        time_labels = [f"Step {index}" for index in range(len(ts_values))]
    rolling_window = max(1, int(request.rolling_window))
    rolling = (
        pd.Series(ts_values).rolling(rolling_window, center=True).mean().tolist()
        if len(ts_values)
        else []
    )
    slope, intercept = trend_analysis(ts_values)
    trend = slope * np.arange(len(ts_values)) + intercept
    anomaly_mask = anomaly_detection(ts_values, request.anomaly_threshold)
    monthly_means: list[float | None] = []
    if len(ts_values) >= 24:
        try:
            datetimes = pd.to_datetime(time_labels)
            month_mask = datetimes.month
            monthly_means = [
                to_float(np.nanmean(ts_values[month_mask == month]))
                for month in range(1, 13)
            ]
        except Exception:
            monthly_means = []
    return {
        "time_labels": time_labels,
        "values": to_float_list(ts_values),
        "rolling": [to_float(value) for value in rolling],
        "trend": to_float_list(trend),
        "anomaly_mask": [bool(value) for value in anomaly_mask.tolist()],
        "slope": slope,
        "intercept": intercept,
        "total_change": float(slope * len(ts_values)),
        "anomaly_count": int(anomaly_mask.sum()),
        "anomaly_pct": float(anomaly_mask.mean() * 100 if len(anomaly_mask) else 0),
        "monthly_means": monthly_means,
        "units": str(da.attrs.get("units", "")),
        "actual_lat": actual_lat,
        "actual_lon": actual_lon,
    }


@app.post("/api/ml_events")
def ml_events(request: MlEventsRequest) -> dict[str, Any]:
    ds, da, _lat_dim, _lon_dim, time_dim = get_active_array(request)
    ts_values = aggregate_time_series(da, "mean")
    time_labels = (
        safe_time_labels(ds[time_dim].values)
        if time_dim and time_dim in ds.coords and len(ds[time_dim]) == len(ts_values)
        else [f"Step {index}" for index in range(len(ts_values))]
    )
    slope, intercept = trend_analysis(ts_values)
    trend = slope * np.arange(len(ts_values)) + intercept
    mean_value = np.nanmean(ts_values)
    std_value = np.nanstd(ts_values) + 1e-9
    z_scores = (ts_values - mean_value) / std_value
    events: list[dict[str, Any]] = []

    for index, z_score in enumerate(z_scores):
        if abs(z_score) > request.anomaly_threshold:
            events.append(
                {
                    "step": index,
                    "date": time_labels[index],
                    "type": "Extreme High" if z_score > 0 else "Extreme Low",
                    "value": f"{ts_values[index]:.4f} {da.attrs.get('units', '')}".strip(),
                    "z_score": f"{z_score:+.2f}σ",
                    "severity": (
                        "Critical"
                        if abs(z_score) > request.anomaly_threshold * 1.5
                        else "Significant"
                    ),
                }
            )

    in_spell = False
    spell_start = 0
    for index, z_score in enumerate(z_scores):
        if z_score > request.anomaly_threshold * 0.6:
            if not in_spell:
                in_spell = True
                spell_start = index
        elif in_spell:
            duration = index - spell_start
            if duration >= request.spell_length:
                events.append(
                    {
                        "step": spell_start,
                        "date": f"{time_labels[spell_start]} -> {time_labels[index - 1]}",
                        "type": "Warm Spell",
                        "value": f"Duration: {duration} steps",
                        "z_score": f"{np.mean(z_scores[spell_start:index]):+.2f}σ avg",
                        "severity": "Prolonged" if duration > request.spell_length * 2 else "Notable",
                    }
                )
            in_spell = False
    if in_spell:
        duration = len(z_scores) - spell_start
        if duration >= request.spell_length:
            events.append(
                {
                    "step": spell_start,
                    "date": f"{time_labels[spell_start]} -> {time_labels[-1]}",
                    "type": "Warm Spell",
                    "value": f"Duration: {duration} steps",
                    "z_score": f"{np.mean(z_scores[spell_start:]):+.2f}σ avg",
                    "severity": "Prolonged" if duration > request.spell_length * 2 else "Notable",
                }
            )

    diffs = np.diff(ts_values)
    diff_threshold = np.nanstd(diffs) * 2.0 if len(diffs) else 0.0
    for index, diff_value in enumerate(diffs):
        if abs(diff_value) > diff_threshold and diff_threshold > 0:
            events.append(
                {
                    "step": index + 1,
                    "date": time_labels[index + 1],
                    "type": "Rapid Rise" if diff_value > 0 else "Rapid Drop",
                    "value": f"Δ {diff_value:+.4f} {da.attrs.get('units', '')}".strip(),
                    "z_score": f"{z_scores[index + 1]:+.2f}σ",
                    "severity": "Sharp",
                }
            )

    running_max = np.maximum.accumulate(ts_values)
    running_min = np.minimum.accumulate(ts_values)
    for index in range(1, len(ts_values)):
        if ts_values[index] > running_max[index - 1]:
            events.append(
                {
                    "step": index,
                    "date": time_labels[index],
                    "type": "Record High",
                    "value": f"{ts_values[index]:.4f} {da.attrs.get('units', '')}".strip(),
                    "z_score": f"{z_scores[index]:+.2f}σ",
                    "severity": "Record",
                }
            )
        elif ts_values[index] < running_min[index - 1]:
            events.append(
                {
                    "step": index,
                    "date": time_labels[index],
                    "type": "Record Low",
                    "value": f"{ts_values[index]:.4f} {da.attrs.get('units', '')}".strip(),
                    "z_score": f"{z_scores[index]:+.2f}σ",
                    "severity": "Record",
                }
            )

    events.sort(key=lambda event: event["step"])
    return {
        "time_labels": time_labels,
        "ts_values": to_float_list(ts_values),
        "trend": to_float_list(trend),
        "events": events,
        "summary": {
            "total": len(events),
            "extreme_anomalies": sum(1 for event in events if "Extreme" in event["type"]),
            "record_breaks": sum(1 for event in events if "Record" in event["type"]),
            "rapid_shifts": sum(1 for event in events if "Rapid" in event["type"]),
        },
        "units": str(da.attrs.get("units", "")),
    }


@app.post("/api/ml_insight")
def ml_insight(request: SessionDatasetRequest) -> dict[str, Any]:
    ds, da, _lat_dim, _lon_dim, time_dim = get_active_array(request)
    ts_values = aggregate_time_series(da, "mean")
    time_labels = (
        safe_time_labels(ds[time_dim].values)
        if time_dim and time_dim in ds.coords and len(ds[time_dim]) == len(ts_values)
        else [f"Step {index}" for index in range(len(ts_values))]
    )
    slope, intercept = trend_analysis(ts_values)
    trend = slope * np.arange(len(ts_values)) + intercept
    mean_value = float(np.nanmean(ts_values))
    std_value = float(np.nanstd(ts_values))
    z_scores = (ts_values - mean_value) / (std_value + 1e-9)
    total_change = float(slope * len(ts_values))
    recent_window = max(1, min(12, len(ts_values) // 4 if len(ts_values) >= 4 else 1))
    recent_mean = float(np.nanmean(ts_values[-recent_window:]))
    historic_mean = float(np.nanmean(ts_values[:-recent_window])) if len(ts_values) > recent_window else mean_value
    recent_delta = recent_mean - historic_mean

    acceleration = 0.0
    slope_first = 0.0
    slope_second = 0.0
    if len(ts_values) > 20:
        halfway = len(ts_values) // 2
        slope_first, _ = trend_analysis(ts_values[:halfway])
        slope_second, _ = trend_analysis(ts_values[halfway:])
        acceleration = slope_second - slope_first

    percentile_pairs = {
        "p05": to_float(np.nanpercentile(ts_values, 5)),
        "p25": to_float(np.nanpercentile(ts_values, 25)),
        "p50": to_float(np.nanpercentile(ts_values, 50)),
        "p75": to_float(np.nanpercentile(ts_values, 75)),
        "p95": to_float(np.nanpercentile(ts_values, 95)),
    }

    decadal_means: list[dict[str, Any]] = []
    if len(ts_values) >= 120:
        try:
            dates = pd.to_datetime(time_labels)
            frame = pd.DataFrame({"year": dates.year, "value": ts_values})
            frame["decade"] = (frame["year"] // 10) * 10
            grouped = frame.groupby("decade", as_index=False)["value"].mean()
            decadal_means = [
                {"label": f"{int(row.decade)}s", "mean": float(row.value)}
                for row in grouped.itertuples()
            ]
        except Exception:
            decadal_means = []

    seasonal_strength = None
    try:
        dates = pd.to_datetime(time_labels)
        monthly = [np.nanmean(ts_values[dates.month == month]) for month in range(1, 13)]
        seasonal_strength = to_float(np.nanstd(monthly) / (np.nanstd(ts_values) + 1e-9))
    except Exception:
        seasonal_strength = None

    variance_ratio = to_float((np.nanvar(trend) + 1e-9) / (np.nanvar(ts_values - trend) + 1e-9))
    signal_to_noise_ratio = to_float(abs(total_change) / (std_value + 1e-9))
    cv = to_float((std_value / abs(mean_value) * 100) if abs(mean_value) > 1e-9 else 0.0)

    max_index = int(np.nanargmax(ts_values)) if len(ts_values) else 0
    min_index = int(np.nanargmin(ts_values)) if len(ts_values) else 0

    cards = [
        {
            "title": "Long-Term Trend",
            "tone": "amber" if total_change > 0 else "cyan",
            "body": (
                f"{da.attrs.get('long_name', request.variable)} is "
                f"{'rising' if slope > 0 else 'falling'} with a total change of "
                f"{total_change:+.4f} {da.attrs.get('units', '')}."
            ).strip(),
        },
        {
            "title": "Recent Period",
            "tone": "blue",
            "body": (
                f"The latest {recent_window} steps average {recent_mean:.4f}, "
                f"which is {recent_delta:+.4f} versus the historical baseline."
            ),
        },
        {
            "title": "Variability",
            "tone": "green" if (cv or 0) < 20 else "amber",
            "body": (
                f"Std dev is {std_value:.4f} {da.attrs.get('units', '')}; "
                f"coefficient of variation is {(cv or 0):.1f}%."
            ).strip(),
        },
    ]
    if len(ts_values) > 20:
        cards.append(
            {
                "title": "Acceleration",
                "tone": "rose" if acceleration > 0 else "cyan",
                "body": (
                    f"First-half slope {slope_first:+.5f}, second-half slope "
                    f"{slope_second:+.5f}, acceleration {acceleration:+.5f}."
                ),
            }
        )

    return {
        "time_labels": time_labels,
        "ts_values": to_float_list(ts_values),
        "trend": to_float_list(trend),
        "z_scores": to_float_list(z_scores),
        "percentiles": percentile_pairs,
        "decadal_means": decadal_means,
        "variance_ratio": variance_ratio,
        "signal_to_noise_ratio": signal_to_noise_ratio,
        "seasonal_strength": seasonal_strength,
        "cards": cards,
        "recent_mean": recent_mean,
        "historic_mean": historic_mean,
        "recent_delta": recent_delta,
        "mean": mean_value,
        "std": std_value,
        "cv": cv,
        "records": {
            "max_value": to_float(ts_values[max_index]),
            "max_date": time_labels[max_index] if time_labels else None,
            "min_value": to_float(ts_values[min_index]),
            "min_date": time_labels[min_index] if time_labels else None,
        },
        "units": str(da.attrs.get("units", "")),
    }


@app.post("/api/ml_models")
def ml_models(request: MlModelsRequest) -> dict[str, Any]:
    ds, da, _lat_dim, _lon_dim, time_dim = get_active_array(request)
    ts_values = aggregate_time_series(da, "mean")
    clean = interpolate_nans(ts_values)
    n_total = len(clean)
    if n_total < 10:
        raise HTTPException(status_code=400, detail="Not enough time steps for model comparison.")
    n_test = max(5, int(round(n_total * 0.2)))
    n_test = min(n_test, max(5, n_total // 2))
    n_train = n_total - n_test
    x_all = np.arange(n_total).reshape(-1, 1)
    x_train = x_all[:n_train]
    x_test = x_all[n_train:]
    x_future = np.arange(n_total, n_total + request.forecast_steps).reshape(-1, 1)
    y_train = clean[:n_train]
    y_test = clean[n_train:]

    models: dict[str, dict[str, Any]] = {}

    linear = LinearRegression().fit(x_train, y_train)
    linear_test = linear.predict(x_test)
    linear_forecast = linear.predict(x_future)
    models["Linear Regression"] = {
        "rmse": float(np.sqrt(mean_squared_error(y_test, linear_test))),
        "forecast": to_float_list(linear_forecast),
        "test_preds": to_float_list(linear_test),
    }

    moving_test, moving_forecast = moving_average_predictions(y_train, y_test, request.forecast_steps)
    models["Moving Average"] = {
        "rmse": float(np.sqrt(mean_squared_error(y_test, moving_test))),
        "forecast": to_float_list(moving_forecast),
        "test_preds": to_float_list(moving_test),
    }

    exp_test, exp_forecast = exponential_smoothing_predictions(y_train, y_test, request.forecast_steps)
    models["Exponential Smoothing"] = {
        "rmse": float(np.sqrt(mean_squared_error(y_test, exp_test))),
        "forecast": to_float_list(exp_forecast),
        "test_preds": to_float_list(exp_test),
    }

    polynomial = Pipeline(
        [
            ("poly", PolynomialFeatures(degree=2, include_bias=False)),
            ("lr", LinearRegression()),
        ]
    ).fit(x_train, y_train)
    poly_test = polynomial.predict(x_test)
    poly_forecast = polynomial.predict(x_future)
    models["Polynomial (deg 2)"] = {
        "rmse": float(np.sqrt(mean_squared_error(y_test, poly_test))),
        "forecast": to_float_list(poly_forecast),
        "test_preds": to_float_list(poly_test),
    }

    ranked = sorted(models.items(), key=lambda item: item[1]["rmse"])
    best_model = ranked[0][0]
    runner_up = ranked[1][1]["rmse"] if len(ranked) > 1 else ranked[0][1]["rmse"]
    improvement_pct = (
        float((runner_up - ranked[0][1]["rmse"]) / runner_up * 100) if runner_up else 0.0
    )
    best_predictions = np.asarray(models[best_model]["test_preds"], dtype=float)
    residuals = y_test - best_predictions

    time_labels = (
        safe_time_labels(ds[time_dim].values)
        if time_dim and time_dim in ds.coords and len(ds[time_dim]) == len(ts_values)
        else [f"Step {index}" for index in range(len(ts_values))]
    )
    return {
        "n_train": n_train,
        "n_test": n_test,
        "models": models,
        "best_model": best_model,
        "improvement_pct": improvement_pct,
        "residuals": to_float_list(residuals),
        "ts_values": to_float_list(clean),
        "time_labels": time_labels,
        "units": str(da.attrs.get("units", "")),
    }


@app.post("/api/compare")
def compare(request: CompareRequest) -> dict[str, Any]:
    if request.filename_a and request.filename_b:
        ds_a = slice_dataset_time(
            get_dataset(request.session_id, request.filename_a),
            request.time_start_idx,
            request.time_end_idx,
        )
        ds_b = slice_dataset_time(
            get_dataset(request.session_id, request.filename_b),
            request.time_start_idx,
            request.time_end_idx,
        )
        if request.variable not in ds_a.data_vars or request.variable not in ds_b.data_vars:
            raise HTTPException(status_code=400, detail="Selected variable is not shared by both datasets.")
        lat_a, lon_a = detect_lat_lon(ds_a)
        lat_b, lon_b = detect_lat_lon(ds_b)
        if not (lat_a and lon_a and lat_b and lon_b):
            raise HTTPException(status_code=400, detail="Could not detect lat/lon in both datasets.")
        slice_a = get_2d_slice(ds_a[request.variable], lat_a, lon_a)
        slice_b = get_2d_slice(ds_b[request.variable], lat_b, lon_b)
        label_a = request.filename_a
        label_b = request.filename_b
        lats = ds_a[lat_a].values
        lons = ds_a[lon_a].values
    elif request.filename and request.time_index_a is not None and request.time_index_b is not None:
        ds = get_dataset(request.session_id, request.filename)
        if request.variable not in ds.data_vars:
            raise HTTPException(status_code=404, detail=f"Variable '{request.variable}' not found.")
        lat_dim, lon_dim = detect_lat_lon(ds)
        time_dim = detect_time(ds)
        if not (lat_dim and lon_dim and time_dim and time_dim in ds.coords):
            raise HTTPException(status_code=400, detail="Dataset must have lat/lon and time coordinates.")
        index_a = max(0, min(int(request.time_index_a), len(ds[time_dim]) - 1))
        index_b = max(0, min(int(request.time_index_b), len(ds[time_dim]) - 1))
        da = ds[request.variable]
        slice_a = get_2d_slice(da.isel({time_dim: index_a}), lat_dim, lon_dim)
        slice_b = get_2d_slice(da.isel({time_dim: index_b}), lat_dim, lon_dim)
        labels = safe_time_labels(ds[time_dim].values)
        label_a = labels[index_a]
        label_b = labels[index_b]
        lats = ds[lat_dim].values
        lons = ds[lon_dim].values
    else:
        raise HTTPException(status_code=400, detail="Comparison request is incomplete.")

    z_a = slice_a.values.astype(float)
    z_b = slice_b.values.astype(float)
    diff = None
    diff_stats: dict[str, Any] = {}
    if z_a.shape == z_b.shape:
        diff = z_b - z_a
        diff_stats = {
            "net_change": float(np.nansum(diff)),
            "warming_cells": int(np.sum(diff > 0)),
            "cooling_cells": int(np.sum(diff < 0)),
            "warming_pct": float(np.mean(diff > 0) * 100),
            "cooling_pct": float(np.mean(diff < 0) * 100),
            "max_anomaly": float(np.nanmax(np.abs(diff))),
        }

    return {
        "lats": to_float_list(lats),
        "lons": to_float_list(lons),
        "z_a": to_float_matrix(z_a),
        "z_b": to_float_matrix(z_b),
        "diff": to_float_matrix(diff) if diff is not None else None,
        "label_a": label_a,
        "label_b": label_b,
        "stats_a": {
            "mean": float(np.nanmean(z_a)),
            "std": float(np.nanstd(z_a)),
        },
        "stats_b": {
            "mean": float(np.nanmean(z_b)),
            "std": float(np.nanstd(z_b)),
        },
        "diff_stats": diff_stats,
        "hist_a": histogram(z_a.flatten()),
        "hist_b": histogram(z_b.flatten()),
        "units": str(slice_a.attrs.get("units", "")),
        "shape_mismatch": z_a.shape != z_b.shape,
        "shape_a": list(z_a.shape),
        "shape_b": list(z_b.shape),
    }


@app.post("/api/story")
def story(request: StoryRequest) -> dict[str, Any]:
    ds, da, lat_dim, lon_dim, time_dim = get_active_array(request)
    if lat_dim is None or lon_dim is None or time_dim is None or time_dim not in da.dims:
        raise HTTPException(status_code=400, detail="Story mode requires a variable with time, lat, and lon dimensions.")
    ts_values = aggregate_time_series(da, "mean")
    time_labels = safe_time_labels(ds[time_dim].values)
    slope, intercept = trend_analysis(ts_values)
    trend = slope * np.arange(len(ts_values)) + intercept
    mean_value = np.nanmean(ts_values)
    std_value = np.nanstd(ts_values) + 1e-9
    z_scores = (ts_values - mean_value) / std_value
    anomaly_mask = np.abs(z_scores) > request.anomaly_threshold
    anomaly_indices = np.where(anomaly_mask)[0]
    mean_spatial = get_2d_slice(da.mean(dim=time_dim), lat_dim, lon_dim).values.astype(float)

    def story_event(index: int) -> dict[str, Any]:
        frame = get_2d_slice(da.isel({time_dim: index}), lat_dim, lon_dim).values.astype(float)
        spatial_anomaly = frame - mean_spatial
        return {
            "step": int(index),
            "date": time_labels[index],
            "value": float(ts_values[index]),
            "z_score": float(z_scores[index]),
            "spatial_z": to_float_matrix(spatial_anomaly),
            "spatial_lats": to_float_list(ds[lat_dim].values),
            "spatial_lons": to_float_list(ds[lon_dim].values),
        }

    ranked_indices = sorted(anomaly_indices.tolist(), key=lambda idx: z_scores[idx], reverse=True)
    top_hot = [story_event(index) for index in ranked_indices[:3]]
    top_cold = [story_event(index) for index in ranked_indices[-3:]]
    future_steps = 30
    future_x = np.arange(len(ts_values), len(ts_values) + future_steps)
    future_values = slope * future_x + intercept
    residual_std = np.nanstd(ts_values - trend)

    return {
        "dataset_name": request.filename,
        "variable": request.variable,
        "long_name": str(da.attrs.get("long_name", request.variable)),
        "units": str(da.attrs.get("units", "")),
        "time_labels": time_labels,
        "ts_values": to_float_list(ts_values),
        "trend": to_float_list(trend),
        "slope": slope,
        "total_change": float(slope * len(ts_values)),
        "mean": float(mean_value),
        "std": float(np.nanstd(ts_values)),
        "anomaly_threshold": request.anomaly_threshold,
        "anomaly_count": int(anomaly_mask.sum()),
        "anomaly_pct": float(np.mean(anomaly_mask) * 100 if len(anomaly_mask) else 0),
        "z_scores": to_float_list(z_scores),
        "top_hot_events": top_hot,
        "top_cold_events": top_cold,
        "forecast": {
            "future_steps": future_steps,
            "future_values": to_float_list(future_values),
            "ci_upper": to_float_list(future_values + 1.96 * residual_std),
            "ci_lower": to_float_list(future_values - 1.96 * residual_std),
        },
    }


@app.post("/api/globe")
def globe(request: GlobeRequest) -> dict[str, Any]:
    ds, da, lat_dim, lon_dim, time_dim = get_active_array(request)
    if lat_dim is None or lon_dim is None:
        raise HTTPException(status_code=400, detail="Could not detect latitude/longitude coordinates.")
    if time_dim and time_dim in da.dims and len(ds[time_dim]) > 0:
        index = max(0, min(int(request.time_index), len(ds[time_dim]) - 1))
        frame = get_2d_slice(da.isel({time_dim: index}), lat_dim, lon_dim)
        date_label = safe_time_labels(ds[time_dim].values)[index]
    else:
        frame = get_2d_slice(da, lat_dim, lon_dim)
        date_label = "No time dimension"

    z_values = frame.values.astype(float)
    lats = ds[lat_dim].values.astype(float)
    lons = ds[lon_dim].values.astype(float)
    lon_grid, lat_grid = np.meshgrid(lons, lats)
    flat_lons = lon_grid.flatten()
    flat_lats = lat_grid.flatten()
    flat_values = z_values.flatten()
    valid = ~np.isnan(flat_values)
    flat_lons = flat_lons[valid]
    flat_lats = flat_lats[valid]
    flat_values = flat_values[valid]
    point_cap = max(1000, int(request.point_cap))
    if len(flat_values) > point_cap:
        sample_indices = np.linspace(0, len(flat_values) - 1, point_cap, dtype=int)
        flat_lons = flat_lons[sample_indices]
        flat_lats = flat_lats[sample_indices]
        flat_values = flat_values[sample_indices]

    lat_step = max(1, len(lats) // max(4, int(request.terrain_max_pts)))
    lon_step = max(1, len(lons) // max(4, int(request.terrain_max_pts)))
    terrain_lon, terrain_lat = np.meshgrid(lons[::lon_step], lats[::lat_step])
    terrain_z = z_values[::lat_step, ::lon_step]

    dlat = abs(float(lats[1] - lats[0])) if len(lats) > 1 else 2.5
    dlon = abs(float(lons[1] - lons[0])) if len(lons) > 1 else 2.5
    marker_size = max(2, int(min(dlat, dlon) * 5.5))
    vmin, vmax = sampled_range(da, lat_dim, lon_dim, time_dim)

    return {
        "globe_points": {
            "lons": to_float_list(flat_lons),
            "lats": to_float_list(flat_lats),
            "values": to_float_list(flat_values),
        },
        "terrain": {
            "lon_grid": to_float_matrix(terrain_lon),
            "lat_grid": to_float_matrix(terrain_lat),
            "z_grid": to_float_matrix(terrain_z),
        },
        "vmin": vmin,
        "vmax": vmax,
        "units": str(da.attrs.get("units", "")),
        "date_label": date_label,
        "marker_size": marker_size,
    }


@app.delete("/api/session/{session_id}")
def delete_session(session_id: str) -> dict[str, str]:
    close_session(session_id)
    return {"status": "deleted"}
