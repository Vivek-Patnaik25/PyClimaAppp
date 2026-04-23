import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../models/app_models.dart';
import '../theme/app_theme.dart';

typedef HeatmapTapCallback = void Function(double lat, double lon);

class ClimateHeatmap extends StatelessWidget {
  const ClimateHeatmap({
    super.key,
    required this.data,
    required this.colorscale,
    this.showGrid = false,
    this.onTap,
    this.selectedLat,
    this.selectedLon,
    this.height = 320,
  });

  final HeatmapData data;
  final String colorscale;
  final bool showGrid;
  final HeatmapTapCallback? onTap;
  final double? selectedLat;
  final double? selectedLon;
  final double height;

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (context, constraints) {
        return GestureDetector(
          onTapDown:
              onTap == null
                  ? null
                  : (details) {
                    final width = constraints.maxWidth;
                    final local = details.localPosition;
                    final rows = data.values.length;
                    final cols = rows == 0 ? 0 : data.values.first.length;
                    if (rows == 0 || cols == 0) return;
                    final row = (local.dy / height * rows).floor().clamp(
                      0,
                      rows - 1,
                    );
                    final col = (local.dx / width * cols).floor().clamp(
                      0,
                      cols - 1,
                    );
                    final lat = data.lats[row] ?? 0;
                    final lon = data.lons[col] ?? 0;
                    onTap?.call(lat, lon);
                  },
          child: SizedBox(
            height: height,
            width: double.infinity,
            child: CustomPaint(
              painter: _HeatmapPainter(
                values: data.values,
                lats: data.lats,
                lons: data.lons,
                vmin: data.vmin,
                vmax: data.vmax,
                colorscale: colorscale,
                showGrid: showGrid,
                selectedLat: selectedLat,
                selectedLon: selectedLon,
              ),
            ),
          ),
        );
      },
    );
  }
}

class HeatmapLegend extends StatelessWidget {
  const HeatmapLegend({
    super.key,
    required this.colorscale,
    required this.minValue,
    required this.maxValue,
    required this.units,
  });

  final String colorscale;
  final double minValue;
  final double maxValue;
  final String units;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Container(
          height: 12,
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(999),
            gradient: LinearGradient(
              colors: List.generate(
                8,
                (index) => ColormapMapper(colorscale).colorAt(index / 7),
              ),
            ),
          ),
        ),
        const SizedBox(height: 8),
        Row(
          children: [
            Text(
              '${minValue.toStringAsFixed(2)} $units',
              style: Theme.of(
                context,
              ).textTheme.bodySmall?.copyWith(color: AppColors.textMuted),
            ),
            const Spacer(),
            Text(
              '${maxValue.toStringAsFixed(2)} $units',
              style: Theme.of(
                context,
              ).textTheme.bodySmall?.copyWith(color: AppColors.textMuted),
            ),
          ],
        ),
      ],
    );
  }
}

class _HeatmapPainter extends CustomPainter {
  _HeatmapPainter({
    required this.values,
    required this.lats,
    required this.lons,
    required this.vmin,
    required this.vmax,
    required this.colorscale,
    required this.showGrid,
    this.selectedLat,
    this.selectedLon,
  });

  final List<List<double?>> values;
  final List<double?> lats;
  final List<double?> lons;
  final double vmin;
  final double vmax;
  final String colorscale;
  final bool showGrid;
  final double? selectedLat;
  final double? selectedLon;

  @override
  void paint(Canvas canvas, Size size) {
    final rows = values.length;
    final cols = rows == 0 ? 0 : values.first.length;
    if (rows == 0 || cols == 0) return;

    final mapper = ColormapMapper(colorscale);
    final cellWidth = size.width / cols;
    final cellHeight = size.height / rows;
    final paint = Paint()..style = PaintingStyle.fill;
    final gridPaint =
        Paint()
          ..style = PaintingStyle.stroke
          ..color = AppColors.line.withValues(alpha: 0.28)
          ..strokeWidth = 0.45;

    for (var row = 0; row < rows; row++) {
      for (var col = 0; col < cols; col++) {
        final value = values[row][col];
        final rect = Rect.fromLTWH(
          col * cellWidth,
          row * cellHeight,
          cellWidth + 0.4,
          cellHeight + 0.4,
        );
        paint.color = mapper.colorForValue(value, vmin, vmax);
        canvas.drawRect(rect, paint);
        if (showGrid) {
          canvas.drawRect(rect, gridPaint);
        }
      }
    }

    if (selectedLat != null &&
        selectedLon != null &&
        lats.isNotEmpty &&
        lons.isNotEmpty) {
      final row = _nearestIndex(lats, selectedLat!);
      final col = _nearestIndex(lons, selectedLon!);
      final center = Offset((col + 0.5) * cellWidth, (row + 0.5) * cellHeight);
      final ring =
          Paint()
            ..style = PaintingStyle.stroke
            ..strokeWidth = 2.5
            ..color = AppColors.cyan;
      canvas.drawCircle(center, math.min(cellWidth, cellHeight) * 0.55, ring);
    }
  }

  int _nearestIndex(List<double?> values, double target) {
    var bestIndex = 0;
    var bestDelta = double.infinity;
    for (var index = 0; index < values.length; index++) {
      final current = values[index] ?? 0;
      final delta = (current - target).abs();
      if (delta < bestDelta) {
        bestIndex = index;
        bestDelta = delta;
      }
    }
    return bestIndex;
  }

  @override
  bool shouldRepaint(covariant _HeatmapPainter oldDelegate) {
    return oldDelegate.values != values ||
        oldDelegate.colorscale != colorscale ||
        oldDelegate.showGrid != showGrid ||
        oldDelegate.selectedLat != selectedLat ||
        oldDelegate.selectedLon != selectedLon ||
        oldDelegate.vmin != vmin ||
        oldDelegate.vmax != vmax;
  }
}

class ColormapMapper {
  ColormapMapper(this.name);

  final String name;

  Color colorForValue(double? value, double min, double max) {
    if (value == null) {
      return AppColors.bg2;
    }
    final span = (max - min).abs() < 1e-6 ? 1.0 : max - min;
    final normalized = ((value - min) / span).clamp(0.0, 1.0);
    return colorAt(normalized);
  }

  Color colorAt(double t) {
    final stops = _stops[name] ?? _stops['RdYlBu_r']!;
    if (t <= stops.first.$1) return stops.first.$2;
    if (t >= stops.last.$1) return stops.last.$2;
    for (var index = 0; index < stops.length - 1; index++) {
      final left = stops[index];
      final right = stops[index + 1];
      if (t >= left.$1 && t <= right.$1) {
        final local = (t - left.$1) / (right.$1 - left.$1);
        return Color.lerp(left.$2, right.$2, local) ?? left.$2;
      }
    }
    return stops.last.$2;
  }

  static final Map<String, List<(double, Color)>> _stops = {
    'RdYlBu_r': [
      (0.0, const Color(0xFF313695)),
      (0.2, const Color(0xFF74ADD1)),
      (0.5, const Color(0xFFFFF7BC)),
      (0.8, const Color(0xFFF46D43)),
      (1.0, const Color(0xFFA50026)),
    ],
    'RdBu_r': [
      (0.0, const Color(0xFF053061)),
      (0.25, const Color(0xFF4393C3)),
      (0.5, const Color(0xFFF7F7F7)),
      (0.75, const Color(0xFFD6604D)),
      (1.0, const Color(0xFF67001F)),
    ],
    'Viridis': [
      (0.0, const Color(0xFF440154)),
      (0.25, const Color(0xFF3B528B)),
      (0.5, const Color(0xFF21918C)),
      (0.75, const Color(0xFF5DC863)),
      (1.0, const Color(0xFFFDE725)),
    ],
    'Plasma': [
      (0.0, const Color(0xFF0D0887)),
      (0.25, const Color(0xFF7E03A8)),
      (0.5, const Color(0xFFCC4778)),
      (0.75, const Color(0xFFF89441)),
      (1.0, const Color(0xFFF0F921)),
    ],
    'Thermal': [
      (0.0, const Color(0xFF042333)),
      (0.3, const Color(0xFF2D87BB)),
      (0.55, const Color(0xFFF6D743)),
      (0.8, const Color(0xFFF17C22)),
      (1.0, const Color(0xFFA50026)),
    ],
    'Jet': [
      (0.0, const Color(0xFF00007F)),
      (0.35, const Color(0xFF00B5FF)),
      (0.5, const Color(0xFF7FFF7F)),
      (0.7, const Color(0xFFFFCF00)),
      (1.0, const Color(0xFF7F0000)),
    ],
    'Turbo': [
      (0.0, const Color(0xFF30123B)),
      (0.25, const Color(0xFF4777EF)),
      (0.5, const Color(0xFF33D17A)),
      (0.75, const Color(0xFFF9C80E)),
      (1.0, const Color(0xFFB30000)),
    ],
    'Cividis': [
      (0.0, const Color(0xFF00204C)),
      (0.25, const Color(0xFF31446B)),
      (0.5, const Color(0xFF666A6D)),
      (0.75, const Color(0xFFA69254)),
      (1.0, const Color(0xFFFFE945)),
    ],
    'Inferno': [
      (0.0, const Color(0xFF000004)),
      (0.25, const Color(0xFF420A68)),
      (0.5, const Color(0xFF932667)),
      (0.75, const Color(0xFFDD513A)),
      (1.0, const Color(0xFFFDE725)),
    ],
    'Magma': [
      (0.0, const Color(0xFF000004)),
      (0.25, const Color(0xFF3B0F70)),
      (0.5, const Color(0xFF8C2981)),
      (0.75, const Color(0xFFDE4968)),
      (1.0, const Color(0xFFFECF92)),
    ],
  };
}
