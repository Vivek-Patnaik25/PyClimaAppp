import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';

import '../theme/app_theme.dart';

class LineSeriesSpec {
  const LineSeriesSpec({
    required this.label,
    required this.values,
    required this.color,
    this.dashed = false,
    this.width = 2.2,
    this.showDotsAt = const <int>{},
  });

  final String label;
  final List<double?> values;
  final Color color;
  final bool dashed;
  final double width;
  final Set<int> showDotsAt;
}

class ClimateLineChart extends StatelessWidget {
  const ClimateLineChart({
    super.key,
    required this.labels,
    required this.series,
    this.minY,
    this.maxY,
    this.height = 280,
  });

  final List<String> labels;
  final List<LineSeriesSpec> series;
  final double? minY;
  final double? maxY;
  final double height;

  @override
  Widget build(BuildContext context) {
    final maxLength = series.fold<int>(
      0,
      (max, item) => item.values.length > max ? item.values.length : max,
    );
    if (maxLength == 0) {
      return const SizedBox(height: 120);
    }

    final allValues =
        series.expand((item) => item.values.whereType<double>()).toList();
    final effectiveMin =
        minY ??
        (allValues.isEmpty ? 0 : allValues.reduce((a, b) => a < b ? a : b));
    final effectiveMax =
        maxY ??
        (allValues.isEmpty ? 1 : allValues.reduce((a, b) => a > b ? a : b));

    return SizedBox(
      height: height,
      child: LineChart(
        LineChartData(
          minX: 0,
          maxX: (maxLength - 1).toDouble(),
          minY: effectiveMin,
          maxY: effectiveMax,
          gridData: FlGridData(
            show: true,
            getDrawingHorizontalLine:
                (_) => const FlLine(color: Color(0xFF1E2D45), strokeWidth: 1),
            getDrawingVerticalLine:
                (_) => const FlLine(color: Color(0x221E2D45), strokeWidth: 1),
          ),
          borderData: FlBorderData(show: false),
          titlesData: FlTitlesData(
            topTitles: const AxisTitles(
              sideTitles: SideTitles(showTitles: false),
            ),
            rightTitles: const AxisTitles(
              sideTitles: SideTitles(showTitles: false),
            ),
            leftTitles: AxisTitles(
              sideTitles: SideTitles(
                reservedSize: 46,
                showTitles: true,
                getTitlesWidget:
                    (value, meta) => Text(
                      value.toStringAsFixed(1),
                      style: const TextStyle(
                        color: AppColors.textMuted,
                        fontSize: 10,
                      ),
                    ),
              ),
            ),
            bottomTitles: AxisTitles(
              sideTitles: SideTitles(
                reservedSize: 32,
                showTitles: true,
                interval: (maxLength / 4).clamp(1, 9999).toDouble(),
                getTitlesWidget: (value, meta) {
                  final index = value.toInt();
                  if (index < 0 || index >= labels.length) {
                    return const SizedBox.shrink();
                  }
                  return Padding(
                    padding: const EdgeInsets.only(top: 8),
                    child: Text(
                      labels[index],
                      style: const TextStyle(
                        color: AppColors.textMuted,
                        fontSize: 10,
                      ),
                      overflow: TextOverflow.ellipsis,
                    ),
                  );
                },
              ),
            ),
          ),
          lineTouchData: LineTouchData(
            touchTooltipData: LineTouchTooltipData(
              getTooltipColor: (_) => AppColors.glassStrong,
            ),
          ),
          lineBarsData: series.map(_lineBar).toList(),
        ),
      ),
    );
  }

  LineChartBarData _lineBar(LineSeriesSpec spec) {
    return LineChartBarData(
      spots: [
        for (var index = 0; index < spec.values.length; index++)
          if (spec.values[index] != null)
            FlSpot(index.toDouble(), spec.values[index]!),
      ],
      color: spec.color,
      barWidth: spec.width,
      dashArray: spec.dashed ? const [8, 5] : null,
      isCurved: false,
      dotData: FlDotData(
        show: spec.showDotsAt.isNotEmpty,
        checkToShowDot:
            (spot, barData) => spec.showDotsAt.contains(spot.x.toInt()),
        getDotPainter:
            (spot, percent, barData, index) => FlDotCirclePainter(
              radius: 4.5,
              color: spec.color,
              strokeWidth: 1.6,
              strokeColor: Colors.white,
            ),
      ),
      belowBarData: BarAreaData(show: false),
    );
  }
}

class ClimateBarChart extends StatelessWidget {
  const ClimateBarChart({
    super.key,
    required this.labels,
    required this.values,
    this.color = AppColors.electric,
    this.height = 220,
  });

  final List<String> labels;
  final List<double?> values;
  final Color color;
  final double height;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      height: height,
      child: BarChart(
        BarChartData(
          alignment: BarChartAlignment.spaceBetween,
          borderData: FlBorderData(show: false),
          gridData: FlGridData(
            show: true,
            drawVerticalLine: false,
            getDrawingHorizontalLine:
                (_) => const FlLine(color: Color(0xFF1E2D45), strokeWidth: 1),
          ),
          titlesData: FlTitlesData(
            topTitles: const AxisTitles(
              sideTitles: SideTitles(showTitles: false),
            ),
            rightTitles: const AxisTitles(
              sideTitles: SideTitles(showTitles: false),
            ),
            leftTitles: AxisTitles(
              sideTitles: SideTitles(
                reservedSize: 42,
                showTitles: true,
                getTitlesWidget:
                    (value, meta) => Text(
                      value.toStringAsFixed(1),
                      style: const TextStyle(
                        color: AppColors.textMuted,
                        fontSize: 10,
                      ),
                    ),
              ),
            ),
            bottomTitles: AxisTitles(
              sideTitles: SideTitles(
                showTitles: true,
                reservedSize: 30,
                getTitlesWidget: (value, meta) {
                  final index = value.toInt();
                  if (index < 0 || index >= labels.length) {
                    return const SizedBox.shrink();
                  }
                  return Text(
                    labels[index],
                    style: const TextStyle(
                      color: AppColors.textMuted,
                      fontSize: 10,
                    ),
                  );
                },
              ),
            ),
          ),
          barGroups: [
            for (var index = 0; index < values.length; index++)
              BarChartGroupData(
                x: index,
                barRods: [
                  BarChartRodData(
                    toY: values[index] ?? 0,
                    color: color,
                    width: 16,
                    borderRadius: BorderRadius.circular(5),
                  ),
                ],
              ),
          ],
        ),
      ),
    );
  }
}
