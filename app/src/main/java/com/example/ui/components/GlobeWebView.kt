package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GlobeData
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GlobeWebView(
    data: GlobeData,
    colorscale: String,
    zExaggeration: Double,
    showContour: Boolean,
    wireframe: Boolean,
    modifier: Modifier = Modifier
) {
    val html = remember(data, colorscale, zExaggeration, showContour, wireframe) {
        buildPlotlyHtml(data, colorscale, zExaggeration, showContour, wireframe)
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(560.dp)
            .clip(RoundedCornerShape(18.dp))
            .testTag("globe_webview"),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#0A0E1A"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                loadDataWithBaseURL("https://cdn.plot.ly/", html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL("https://cdn.plot.ly/", html, "text/html", "UTF-8", null)
            }
        }
    )
}

private fun List<Double?>.toJsonArray(): JsonArray = buildJsonArray {
    forEach { v ->
        if (v == null || v.isNaN() || v.isInfinite()) add(JsonNull) else add(JsonPrimitive(v))
    }
}

private fun List<List<Double?>>.toJsonMatrix(scale: Double = 1.0): JsonArray = buildJsonArray {
    forEach { row ->
        add(
            buildJsonArray {
                row.forEach { v ->
                    if (v == null || v.isNaN() || v.isInfinite()) {
                        add(JsonNull)
                    } else {
                        add(JsonPrimitive(v * scale))
                    }
                }
            }
        )
    }
}

private fun buildPlotlyHtml(
    data: GlobeData,
    colorscale: String,
    zExaggeration: Double,
    showContour: Boolean,
    wireframe: Boolean
): String {
    val payload = buildJsonObject {
        put(
            "globe_traces",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("type", "scattergeo")
                        put("lon", data.globePoints.lons.toJsonArray())
                        put("lat", data.globePoints.lats.toJsonArray())
                        put("mode", "markers")
                        put(
                            "marker",
                            buildJsonObject {
                                put("color", data.globePoints.values.toJsonArray())
                                put("colorscale", colorscale)
                                put("cmin", data.vmin)
                                put("cmax", data.vmax)
                                put("size", data.markerSize)
                                put("opacity", 0.95)
                            }
                        )
                    }
                )
            }
        )
        put(
            "globe_layout",
            buildJsonObject {
                put("paper_bgcolor", "#0a0e1a")
                put("plot_bgcolor", "#0a0e1a")
                put("font", buildJsonObject { put("color", "#e9f2ff") })
                put(
                    "margin",
                    buildJsonObject {
                        put("l", 0); put("r", 0); put("t", 20); put("b", 0)
                    }
                )
                put(
                    "geo",
                    buildJsonObject {
                        put("projection", buildJsonObject { put("type", "orthographic") })
                        put("showocean", true)
                        put("oceancolor", "#0d1b2e")
                        put("showland", true)
                        put("landcolor", "#183024")
                        put("showcoastlines", true)
                        put("coastlinecolor", "#8db5ff")
                        put("countrycolor", "#5b7799")
                        put("showcountries", true)
                        put("bgcolor", "#0a0e1a")
                    }
                )
            }
        )
        put(
            "terrain_traces",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("type", "surface")
                        put("x", data.terrain.lonGrid.toJsonMatrix())
                        put("y", data.terrain.latGrid.toJsonMatrix())
                        put("z", data.terrain.zGrid.toJsonMatrix(zExaggeration))
                        put("colorscale", colorscale)
                        put("showscale", false)
                        put("hidesurface", wireframe)
                        put(
                            "contours",
                            buildJsonObject {
                                put(
                                    "z",
                                    buildJsonObject {
                                        put("show", showContour)
                                        put("usecolormap", true)
                                    }
                                )
                            }
                        )
                    }
                )
            }
        )
        put(
            "terrain_layout",
            buildJsonObject {
                put("paper_bgcolor", "#0a0e1a")
                put("plot_bgcolor", "#0a0e1a")
                put("font", buildJsonObject { put("color", "#e9f2ff") })
                put(
                    "margin",
                    buildJsonObject {
                        put("l", 0); put("r", 0); put("t", 10); put("b", 0)
                    }
                )
                put(
                    "scene",
                    buildJsonObject {
                        put("bgcolor", "#0a0e1a")
                        put("xaxis", buildJsonObject { put("title", "Longitude") })
                        put("yaxis", buildJsonObject { put("title", "Latitude") })
                        put("zaxis", buildJsonObject { put("title", data.units) })
                    }
                )
            }
        )
    }.toString()

    return """
<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <script src="https://cdn.plot.ly/plotly-latest.min.js"></script>
  <style>
    html, body { margin: 0; padding: 0; background: #0a0e1a; overflow-x: hidden; }
    #globe, #terrain { width: 100%; }
    #globe { height: 280px; }
    #terrain { height: 270px; }
  </style>
</head>
<body>
  <div id="globe"></div>
  <div id="terrain"></div>
  <script>
    const payload = $payload;
    if (window.Plotly) {
      Plotly.newPlot('globe', payload.globe_traces, payload.globe_layout, {displayModeBar: false, responsive: true});
      Plotly.newPlot('terrain', payload.terrain_traces, payload.terrain_layout, {displayModeBar: false, responsive: true});
    }
  </script>
</body>
</html>
""".trimIndent()
}
