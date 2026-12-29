package com.example.ui.components

import android.annotation.SuppressLint
import android.util.LruCache
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.EdaInk
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

private const val TILE_PROXY_HOST = "tiles.borrason.app"
private const val TILE_USER_AGENT = "BorrasonDeliveryApp/1.0 (Android)"

// Shared lightweight in-memory tile cache (~8 MB cap max) for snappy pan & zoom
private object WorldTileCache {
    private val cache = object : LruCache<String, ByteArray>(180) {
        override fun sizeOf(key: String, value: ByteArray): Int = 1
    }

    fun get(key: String): ByteArray? = cache.get(key)
    fun put(key: String, bytes: ByteArray) {
        if (bytes.isNotEmpty() && bytes.size < 250_000) {
            cache.put(key, bytes)
        }
    }

    fun fetchTile(z: Int, x: Int, y: Int): ByteArray? {
        val key = "$z/$x/$y"
        get(key)?.let { return it }

        val mirrors = listOf(
            "https://tile.openstreetmap.org/$z/$x/$y.png",
            "https://a.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png",
            "https://b.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png",
            "https://tile.openstreetmap.fr/hot/$z/$x/$y.png"
        )

        for (tileUrl in mirrors) {
            val bytes = runCatching {
                val conn = (URL(tileUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", TILE_USER_AGENT)
                    setRequestProperty("Accept", "image/png,image/*;q=0.8")
                }
                try {
                    if (conn.responseCode == 200) {
                        conn.inputStream.use { it.readBytes() }
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (bytes != null && bytes.size > 100) {
                put(key, bytes)
                return bytes
            }
        }
        return null
    }
}

/**
 * Lightweight, zero-dependency, full-world interactive OpenStreetMap viewer.
 * Intercepts tile requests in Kotlin with a proper User-Agent, in-memory cache,
 * and multi-mirror fallback (OSM -> CartoDB Voyager -> OSM HOT) so tiles load
 * reliably across emulators, WebView versions, and real Android devices.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WorldSlippyMapView(
    centerLat: Double,
    centerLon: Double,
    zoom: Int,
    pinLat: Double,
    pinLon: Double,
    pinColorHex: String = "#1D1D22",
    zones: List<DeliveryZone> = emptyList(),
    flyToRequestKey: Any? = null,
    onMapTap: (lat: Double, lon: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageReady by remember { mutableStateOf(false) }
    var tilesLoaded by remember { mutableStateOf(false) }
    var tilesFailed by remember { mutableStateOf(false) }
    val latestOnMapTap by rememberUpdatedState(onMapTap)

    val zonesJson = remember(zones) {
        val arr = JSONArray()
        zones.forEach { z ->
            if (z.enabled) {
                arr.put(
                    JSONObject()
                        .put("lat", z.lat)
                        .put("lon", z.lon)
                        .put("radiusKm", z.radiusKm)
                        .put("name", z.name)
                )
            }
        }
        arr.toString()
    }

    LaunchedEffect(pageReady, zonesJson, webViewRef) {
        if (pageReady) {
            val escaped = JSONObject.quote(zonesJson)
            webViewRef?.evaluateJavascript("window.mapSetZones && window.mapSetZones($escaped);", null)
        }
    }

    LaunchedEffect(pageReady, pinLat, pinLon, pinColorHex, webViewRef) {
        if (pageReady) {
            val escapedColor = JSONObject.quote(pinColorHex)
            webViewRef?.evaluateJavascript("window.mapSetPin && window.mapSetPin($pinLat, $pinLon, $escapedColor);", null)
        }
    }

    LaunchedEffect(pageReady, flyToRequestKey, webViewRef) {
        if (pageReady && flyToRequestKey != null) {
            webViewRef?.evaluateJavascript("window.mapFlyTo && window.mapFlyTo($centerLat, $centerLon, $zoom);", null)
        }
    }

    Box(
        modifier = modifier
            .heightIn(min = 220.dp)
            .background(Color(0xFFDDE8F0))
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#DDE8F0"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString = "${settings.userAgentString} $TILE_USER_AGENT"

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onMapTap(lat: Double, lon: Double) {
                                post { latestOnMapTap(lat, lon) }
                            }

                            @JavascriptInterface
                            fun onTileState(loadedCount: Int, failedCount: Int) {
                                post {
                                    if (loadedCount > 0) {
                                        tilesLoaded = true
                                        tilesFailed = false
                                    } else if (failedCount >= 3) {
                                        tilesFailed = true
                                    }
                                }
                            }
                        },
                        "AndroidMap"
                    )

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val uri = request?.url ?: return null
                            if (!uri.host.equals(TILE_PROXY_HOST, ignoreCase = true)) return null
                            val parts = uri.pathSegments // [z, x, y.png]
                            if (parts.size != 3) return null
                            val z = parts[0].toIntOrNull() ?: return null
                            val x = parts[1].toIntOrNull() ?: return null
                            val y = parts[2].removeSuffix(".png").toIntOrNull() ?: return null

                            val bytes = WorldTileCache.fetchTile(z, x, y) ?: return WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                502,
                                "Bad Gateway",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                            return WebResourceResponse(
                                "image/png",
                                null,
                                200,
                                "OK",
                                mapOf("Cache-Control" to "public, max-age=86400"),
                                ByteArrayInputStream(bytes)
                            )
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            pageReady = true
                            val escapedZones = JSONObject.quote(zonesJson)
                            val escapedColor = JSONObject.quote(pinColorHex)
                            view?.evaluateJavascript(
                                "window.mapInit && window.mapInit($centerLat, $centerLon, $zoom, $pinLat, $pinLon, $escapedColor, $escapedZones);",
                                null
                            )
                        }
                    }

                    loadDataWithBaseURL(
                        "https://borrason.local/",
                        WORLD_MAP_HTML,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            },
            onRelease = { wv ->
                wv.stopLoading()
                wv.destroy()
                webViewRef = null
            }
        )

        // Subtle loading indicator until first map tile renders
        if (!tilesLoaded && !tilesFailed) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = EdaInk,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Xarita yuklanmoqda...",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EdaInk
                    )
                }
            }
        }

        if (tilesFailed && !tilesLoaded) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.95f),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clickable {
                        tilesFailed = false
                        webViewRef?.evaluateJavascript("window.mapRetryTiles && window.mapRetryTiles();", null)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Qayta yuklash", tint = EdaInk, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Xarita yuklanmadi — qayta urinish",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EdaInk
                    )
                }
            }
        }

        // Zoom + World Reset controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        webViewRef?.evaluateJavascript("window.mapZoomBy && window.mapZoomBy(1);", null)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Yaqinlashtirish", tint = EdaInk, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        webViewRef?.evaluateJavascript("window.mapZoomBy && window.mapZoomBy(-1);", null)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Uzoqlashtirish", tint = EdaInk, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        webViewRef?.evaluateJavascript("window.mapFlyTo && window.mapFlyTo(30.0, 20.0, 2);", null)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Public, contentDescription = "Butun dunyo xaritasi", tint = EdaInk, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

private const val WORLD_MAP_HTML = """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no" />
<style>
  html, body { margin:0; padding:0; width:100%; height:100%; overflow:hidden; background:#dde8f0; touch-action:none; font-family:sans-serif; }
  canvas { display:block; width:100%; height:100%; }
  .attr { position:fixed; bottom:3px; left:6px; font-size:9px; color:#334; background:rgba(255,255,255,0.78); padding:1px 5px; border-radius:4px; pointer-events:none; }
</style>
</head>
<body>
<canvas id="m"></canvas>
<div class="attr">© OpenStreetMap</div>
<script>
(function(){
  var canvas = document.getElementById('m');
  var ctx = canvas.getContext('2d');
  var tileCache = {};
  var loadedCount = 0;
  var failedCount = 0;
  var cLat = 41.2995, cLon = 69.2401, zoom = 10;
  var pinLat = 41.2995, pinLon = 69.2401, pinColor = '#1D1D22';
  var zones = [];
  var dpr = window.devicePixelRatio || 1;
  var W = 0, H = 0;
  var resizeTimer = null;

  function drawRoundedRect(x, y, w, h, r) {
    var rad = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + rad, y);
    ctx.lineTo(x + w - rad, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
    ctx.lineTo(x + w, y + h - rad);
    ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
    ctx.lineTo(x + rad, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
    ctx.lineTo(x, y + rad);
    ctx.quadraticCurveTo(x, y, x + rad, y);
    ctx.closePath();
  }

  function resize() {
    dpr = window.devicePixelRatio || 1;
    var nw = canvas.clientWidth || window.innerWidth || 0;
    var nh = canvas.clientHeight || window.innerHeight || 0;
    if (nw <= 0 || nh <= 0) {
      if (!resizeTimer) {
        resizeTimer = setTimeout(function(){ resizeTimer = null; resize(); }, 80);
      }
      return;
    }
    W = nw; H = nh;
    canvas.width = Math.max(1, Math.floor(W * dpr));
    canvas.height = Math.max(1, Math.floor(H * dpr));
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    render();
  }
  window.addEventListener('resize', resize);
  if (typeof ResizeObserver !== 'undefined') {
    try { new ResizeObserver(resize).observe(canvas); } catch(_) {}
  }

  function clampLat(lat) { return Math.max(-84, Math.min(84, lat)); }
  function normLon(lon) { return ((((lon + 180) % 360) + 360) % 360) - 180; }
  function latLonToWorld(lat, lon, z) {
    var scale = 256 * Math.pow(2, z);
    var x = ((lon + 180) / 360) * scale;
    var rad = clampLat(lat) * Math.PI / 180;
    var y = (0.5 - Math.log((1 + Math.sin(rad)) / (1 - Math.sin(rad))) / (4 * Math.PI)) * scale;
    return { x: x, y: y };
  }
  function worldToLatLon(x, y, z) {
    var scale = 256 * Math.pow(2, z);
    var lon = normLon((x / scale) * 360 - 180);
    var n = Math.PI - (2 * Math.PI * y) / scale;
    var lat = clampLat(180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
    return { lat: lat, lon: lon };
  }
  function kmToPixels(km, lat, z) {
    var metersPerPx = 156543.03392 * Math.cos(lat * Math.PI / 180) / Math.pow(2, z);
    return Math.max(6, (km * 1000) / Math.max(0.01, metersPerPx));
  }

  function notifyTileState() {
    if (window.AndroidMap && window.AndroidMap.onTileState) {
      window.AndroidMap.onTileState(loadedCount, failedCount);
    }
  }

  function getTile(z, x, y) {
    var n = Math.pow(2, z);
    var wx = ((x % n) + n) % n;
    if (y < 0 || y >= n) return null;
    var key = z + '/' + wx + '/' + y;
    var entry = tileCache[key];
    if (!entry) {
      var img = new Image();
      entry = { img: img, failed: false };
      img.onload = function() {
        loadedCount++;
        entry.failed = false;
        notifyTileState();
        render();
      };
      img.onerror = function() {
        failedCount++;
        entry.failed = true;
        notifyTileState();
      };
      img.src = 'https://tiles.borrason.app/' + key + '.png';
      tileCache[key] = entry;
      var keys = Object.keys(tileCache);
      if (keys.length > 180) {
        delete tileCache[keys[0]];
      }
    }
    return entry;
  }

  function render() {
    if (!W || !H) return;
    ctx.fillStyle = '#dde8f0';
    ctx.fillRect(0, 0, W, H);
    var center = latLonToWorld(cLat, cLon, zoom);
    var minX = Math.floor((center.x - W / 2) / 256);
    var maxX = Math.floor((center.x + W / 2) / 256);
    var minY = Math.floor((center.y - H / 2) / 256);
    var maxY = Math.floor((center.y + H / 2) / 256);

    for (var tx = minX; tx <= maxX; tx++) {
      for (var ty = minY; ty <= maxY; ty++) {
        var entry = getTile(zoom, tx, ty);
        var dx = Math.floor(tx * 256 - center.x + W / 2);
        var dy = Math.floor(ty * 256 - center.y + H / 2);
        if (entry && entry.img && entry.img.complete && entry.img.naturalWidth > 0) {
          ctx.drawImage(entry.img, dx, dy, 256, 256);
        } else {
          ctx.fillStyle = '#e7eef2';
          ctx.fillRect(dx, dy, 256, 256);
          ctx.strokeStyle = '#d3dee5';
          ctx.lineWidth = 1;
          ctx.strokeRect(dx, dy, 256, 256);
        }
      }
    }

    // Draw enabled delivery zones (real geographic radius)
    for (var i = 0; i < zones.length; i++) {
      var z = zones[i];
      var wp = latLonToWorld(z.lat, z.lon, zoom);
      var sx = wp.x - center.x + W / 2;
      var sy = wp.y - center.y + H / 2;
      var r = kmToPixels(z.radiusKm || 25, z.lat, zoom);
      ctx.beginPath();
      ctx.arc(sx, sy, r, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(22, 163, 74, 0.22)';
      ctx.fill();
      ctx.lineWidth = 2;
      ctx.strokeStyle = 'rgba(22, 163, 74, 0.85)';
      ctx.stroke();

      ctx.beginPath();
      ctx.arc(sx, sy, 6, 0, Math.PI * 2);
      ctx.fillStyle = '#16A34A';
      ctx.fill();
      ctx.lineWidth = 2;
      ctx.strokeStyle = '#FFFFFF';
      ctx.stroke();

      if (z.name) {
        ctx.font = 'bold 11px sans-serif';
        var tw = ctx.measureText(z.name).width;
        ctx.fillStyle = 'rgba(22, 163, 74, 0.94)';
        drawRoundedRect(sx - tw / 2 - 6, sy - 26, tw + 12, 18, 9);
        ctx.fill();
        ctx.fillStyle = '#FFFFFF';
        ctx.fillText(z.name, sx - tw / 2, sy - 13);
      }
    }

    // Draw active pin marker
    var pp = latLonToWorld(pinLat, pinLon, zoom);
    var px = pp.x - center.x + W / 2;
    var py = pp.y - center.y + H / 2;
    ctx.beginPath();
    ctx.arc(px, py, 10, 0, Math.PI * 2);
    ctx.fillStyle = 'rgba(0,0,0,0.18)';
    ctx.fill();

    ctx.beginPath();
    ctx.moveTo(px, py);
    ctx.bezierCurveTo(px - 16, py - 18, px - 14, py - 38, px, py - 38);
    ctx.bezierCurveTo(px + 14, py - 38, px + 16, py - 18, px, py);
    ctx.closePath();
    ctx.fillStyle = pinColor;
    ctx.fill();
    ctx.lineWidth = 2.5;
    ctx.strokeStyle = '#FFFFFF';
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(px, py - 24, 5.5, 0, Math.PI * 2);
    ctx.fillStyle = '#FFFFFF';
    ctx.fill();
  }

  var dragging = false, moved = false, startX = 0, startY = 0, lastX = 0, lastY = 0, startCenter = null;
  var pinchDist = 0, pinchStartZoom = zoom;

  function dist(t1, t2) { return Math.hypot(t1.clientX - t2.clientX, t1.clientY - t2.clientY); }

  canvas.addEventListener('touchstart', function(e){
    if (e.touches.length === 2) {
      dragging = false;
      pinchDist = dist(e.touches[0], e.touches[1]);
      pinchStartZoom = zoom;
      return;
    }
    if (e.touches.length === 1) {
      dragging = true; moved = false;
      startX = lastX = e.touches[0].clientX;
      startY = lastY = e.touches[0].clientY;
      startCenter = latLonToWorld(cLat, cLon, zoom);
    }
  }, { passive: false });

  canvas.addEventListener('touchmove', function(e){
    e.preventDefault();
    if (e.touches.length === 2 && pinchDist > 0) {
      var nd = dist(e.touches[0], e.touches[1]);
      var delta = Math.round(Math.log2(nd / pinchDist));
      var nz = Math.max(2, Math.min(18, pinchStartZoom + delta));
      if (nz !== zoom) { zoom = nz; render(); }
      return;
    }
    if (dragging && e.touches.length === 1) {
      var x = e.touches[0].clientX;
      var y = e.touches[0].clientY;
      if (Math.hypot(x - startX, y - startY) > 7) moved = true;
      var ll = worldToLatLon(startCenter.x - (x - startX), startCenter.y - (y - startY), zoom);
      cLat = ll.lat; cLon = ll.lon; lastX = x; lastY = y;
      render();
    }
  }, { passive: false });

  canvas.addEventListener('touchend', function(e){
    if (dragging && !moved && e.touches.length === 0) {
      var center = latLonToWorld(cLat, cLon, zoom);
      var ll = worldToLatLon(center.x + (lastX - W / 2), center.y + (lastY - H / 2), zoom);
      pinLat = ll.lat; pinLon = ll.lon; render();
      if (window.AndroidMap && window.AndroidMap.onMapTap) {
        window.AndroidMap.onMapTap(ll.lat, ll.lon);
      }
    }
    dragging = false;
  });

  var mDown = false;
  canvas.addEventListener('mousedown', function(e){
    mDown = true; moved = false; startX = lastX = e.clientX; startY = lastY = e.clientY;
    startCenter = latLonToWorld(cLat, cLon, zoom);
  });
  window.addEventListener('mousemove', function(e){
    if (!mDown) return;
    if (Math.hypot(e.clientX - startX, e.clientY - startY) > 6) moved = true;
    var ll = worldToLatLon(startCenter.x - (e.clientX - startX), startCenter.y - (e.clientY - startY), zoom);
    cLat = ll.lat; cLon = ll.lon; lastX = e.clientX; lastY = e.clientY;
    render();
  });
  window.addEventListener('mouseup', function(e){
    if (mDown && !moved) {
      var center = latLonToWorld(cLat, cLon, zoom);
      var ll = worldToLatLon(center.x + (e.clientX - W / 2), center.y + (e.clientY - H / 2), zoom);
      pinLat = ll.lat; pinLon = ll.lon; render();
      if (window.AndroidMap && window.AndroidMap.onMapTap) {
        window.AndroidMap.onMapTap(ll.lat, ll.lon);
      }
    }
    mDown = false;
  });

  window.mapInit = function(lat, lon, z, pLat, pLon, pCol, zJson) {
    cLat = lat; cLon = lon; zoom = Math.max(2, Math.min(18, z));
    pinLat = pLat; pinLon = pLon; pinColor = pCol || '#1D1D22';
    try { zones = JSON.parse(zJson || '[]'); } catch(_) { zones = []; }
    resize();
  };
  window.mapFlyTo = function(lat, lon, z) {
    cLat = clampLat(lat); cLon = normLon(lon);
    if (typeof z === 'number') zoom = Math.max(2, Math.min(18, z));
    render();
  };
  window.mapSetPin = function(lat, lon, col) {
    pinLat = clampLat(lat); pinLon = normLon(lon);
    if (col) pinColor = col;
    render();
  };
  window.mapSetZones = function(zJson) {
    try { zones = JSON.parse(zJson || '[]'); } catch(_) { zones = []; }
    render();
  };
  window.mapZoomBy = function(d) {
    zoom = Math.max(2, Math.min(18, zoom + d));
    render();
  };
  window.mapRetryTiles = function() {
    tileCache = {};
    failedCount = 0;
    render();
  };
  resize();
})();
</script>
</body>
</html>
"""
