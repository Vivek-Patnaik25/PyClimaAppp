import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:webview_flutter/webview_flutter.dart';

import '../models/app_models.dart';

class GlobeWebView extends StatefulWidget {
  const GlobeWebView({
    super.key,
    required this.data,
    required this.colorscale,
    required this.zExaggeration,
    required this.showContour,
    required this.wireframe,
  });

  final GlobeData data;
  final String colorscale;
  final double zExaggeration;
  final bool showContour;
  final bool wireframe;

  @override
  State<GlobeWebView> createState() => _GlobeWebViewState();
}

class _GlobeWebViewState extends State<GlobeWebView> {
  late final WebViewController _controller;

  @override
  void initState() {
    super.initState();
    _controller =
        WebViewController()..setJavaScriptMode(JavaScriptMode.unrestricted);
    _loadHtml();
  }

  @override
  void didUpdateWidget(covariant GlobeWebView oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.data != widget.data ||
        oldWidget.colorscale != widget.colorscale ||
        oldWidget.zExaggeration != widget.zExaggeration ||
        oldWidget.showContour != widget.showContour ||
        oldWidget.wireframe != widget.wireframe) {
      _loadHtml();
    }
  }

  Future<void> _loadHtml() async {
    final payload = jsonEncode({
      'globe_traces': [
        {
          'type': 'scattergeo',
          'lon': widget.data.globePoints.lons,
          'lat': widget.data.globePoints.lats,
          'mode': 'markers',
          'marker': {
            'color': widget.data.globePoints.values,
            'colorscale': widget.colorscale,
            'cmin': widget.data.vmin,
            'cmax': widget.data.vmax,
            'size': widget.data.markerSize,
            'opacity': 0.95,
          },
        },
      ],
      'globe_layout': {
        'paper_bgcolor': '#0a0e1a',
        'plot_bgcolor': '#0a0e1a',
        'font': {'color': '#e9f2ff'},
        'margin': {'l': 0, 'r': 0, 't': 20, 'b': 0},
        'geo': {
          'projection': {'type': 'orthographic'},
          'showocean': true,
          'oceancolor': '#0d1b2e',
          'showland': true,
          'landcolor': '#183024',
          'showcoastlines': true,
          'coastlinecolor': '#8db5ff',
          'countrycolor': '#5b7799',
          'showcountries': true,
          'bgcolor': '#0a0e1a',
        },
      },
      'terrain_traces': [
        {
          'type': 'surface',
          'x': widget.data.terrain.lonGrid,
          'y': widget.data.terrain.latGrid,
          'z':
              widget.data.terrain.zGrid
                  .map(
                    (row) =>
                        row
                            .map(
                              (value) =>
                                  value == null
                                      ? null
                                      : value * widget.zExaggeration,
                            )
                            .toList(),
                  )
                  .toList(),
          'colorscale': widget.colorscale,
          'showscale': false,
          'hidesurface': widget.wireframe,
          'contours': {
            'z': {'show': widget.showContour, 'usecolormap': true},
          },
        },
      ],
      'terrain_layout': {
        'paper_bgcolor': '#0a0e1a',
        'plot_bgcolor': '#0a0e1a',
        'font': {'color': '#e9f2ff'},
        'margin': {'l': 0, 'r': 0, 't': 10, 'b': 0},
        'scene': {
          'bgcolor': '#0a0e1a',
          'xaxis': {'title': 'Longitude'},
          'yaxis': {'title': 'Latitude'},
          'zaxis': {'title': widget.data.units},
        },
      },
    });

    final html = '''
<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <script src="https://cdn.plot.ly/plotly-latest.min.js"></script>
  <style>
    html, body { margin: 0; padding: 0; background: #0a0e1a; }
    #globe, #terrain { width: 100%; }
    #globe { height: 46vh; }
    #terrain { height: 42vh; }
  </style>
</head>
<body>
  <div id="globe"></div>
  <div id="terrain"></div>
  <script>
    const payload = $payload;
    Plotly.newPlot('globe', payload.globe_traces, payload.globe_layout, {displayModeBar: false, responsive: true});
    Plotly.newPlot('terrain', payload.terrain_traces, payload.terrain_layout, {displayModeBar: false, responsive: true});
  </script>
</body>
</html>
''';
    await _controller.loadHtmlString(html);
  }

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(18),
      child: SizedBox(
        height: 560,
        child: WebViewWidget(controller: _controller),
      ),
    );
  }
}
