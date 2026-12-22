package com.alva.music.playback

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * WebView subclass that keeps audio playback alive when the Activity moves to the background
 * or the screen locks (preventing Chromium's automatic window-visibility pause).
 */
@SuppressLint("ViewConstructor")
class AlvaKeepAliveWebView(context: Context) : WebView(context) {
    @Volatile
    var keepAliveInBackground: Boolean = true

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepAliveInBackground && (visibility == View.GONE || visibility == View.INVISIBLE)) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }
}

/**
 * Official YouTube HTML5 IFrame Player bridge with background keep-alive support.
 * Plays tracks instantly with zero HTTP 403 / PO-token blocks — matching REFEL-macOS.
 */
class AlvaWebPlayerHost(
    context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onWebPlayerReady()
        fun onWebPlayerStateChanged(isPlaying: Boolean, isBuffering: Boolean, isEnded: Boolean)
        fun onWebPlayerProgress(positionMs: Long, durationMs: Long)
        fun onWebPlayerError(errorCode: Int, message: String)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isPlayerReady = false
    private var isPageLoaded = false
    private var pendingVideoId: String? = null
    private var pendingVolume: Int = 100

    @SuppressLint("SetJavaScriptEnabled")
    val webView: AlvaKeepAliveWebView = AlvaKeepAliveWebView(context.applicationContext).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setBackgroundColor(Color.BLACK)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            loadWithOverviewMode = true
            useWideViewPort = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString = MOBILE_SAFE_UA
        }
        webChromeClient = WebChromeClient()
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean = true
        }
        addJavascriptInterface(Bridge(), "AlvaBridge")
    }

    init {
        loadPlayerHtml()
    }

    private fun loadPlayerHtml() {
        if (isPageLoaded) return
        isPageLoaded = true
        webView.loadDataWithBaseURL(
            BASE_URL,
            buildPlayerHtml(),
            "text/html",
            "UTF-8",
            null
        )
    }

    fun loadVideo(videoId: String) {
        mainHandler.post {
            pendingVideoId = videoId
            webView.keepAliveInBackground = true
            webView.resumeTimers()
            if (isPlayerReady) {
                execJs("window.alvaLoad('${escapeJs(videoId)}');")
            }
        }
    }

    fun play() {
        mainHandler.post {
            webView.keepAliveInBackground = true
            webView.resumeTimers()
            if (isPlayerReady) execJs("window.alvaPlay();")
        }
    }

    fun pause() {
        mainHandler.post {
            if (isPlayerReady) execJs("window.alvaPause();")
        }
    }

    fun stop() {
        mainHandler.post {
            pendingVideoId = null
            webView.keepAliveInBackground = false
            if (isPlayerReady) execJs("window.alvaStop();")
        }
    }

    fun seekTo(positionMs: Long) {
        val seconds = (positionMs / 1000.0).coerceAtLeast(0.0)
        mainHandler.post {
            if (isPlayerReady) execJs("window.alvaSeek($seconds);")
        }
    }

    fun setVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        pendingVolume = clamped
        mainHandler.post {
            if (isPlayerReady) execJs("window.alvaSetVolume($clamped);")
        }
    }

    fun detachFromParent() {
        val action = {
            (webView.parent as? ViewGroup)?.removeView(webView)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) action()
        else mainHandler.post { action() }
    }

    private fun execJs(script: String) {
        runCatching {
            webView.evaluateJavascript(script, null)
        }.onFailure {
            Log.w(TAG, "JS eval failed", it)
        }
    }

    private fun escapeJs(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    private inner class Bridge {
        @JavascriptInterface
        fun onReady() {
            mainHandler.post {
                isPlayerReady = true
                execJs("window.alvaSetVolume($pendingVolume);")
                val videoId = pendingVideoId
                if (!videoId.isNullOrBlank()) {
                    execJs("window.alvaLoad('${escapeJs(videoId)}');")
                }
                listener.onWebPlayerReady()
            }
        }

        @JavascriptInterface
        fun onStateChange(stateCode: Int) {
            mainHandler.post {
                when (stateCode) {
                    1 -> listener.onWebPlayerStateChanged(isPlaying = true, isBuffering = false, isEnded = false)
                    2 -> listener.onWebPlayerStateChanged(isPlaying = false, isBuffering = false, isEnded = false)
                    3 -> listener.onWebPlayerStateChanged(isPlaying = false, isBuffering = true, isEnded = false)
                    0 -> listener.onWebPlayerStateChanged(isPlaying = false, isBuffering = false, isEnded = true)
                    5 -> listener.onWebPlayerStateChanged(isPlaying = false, isBuffering = false, isEnded = false)
                }
            }
        }

        @JavascriptInterface
        fun onProgress(currentSeconds: Double, durationSeconds: Double) {
            mainHandler.post {
                val posMs = (currentSeconds * 1000.0).toLong().coerceAtLeast(0L)
                val durMs = (durationSeconds * 1000.0).toLong().coerceAtLeast(0L)
                listener.onWebPlayerProgress(posMs, durMs)
            }
        }

        @JavascriptInterface
        fun onError(code: Int) {
            mainHandler.post {
                val msg = when (code) {
                    2 -> "Invalid YouTube track ID."
                    5 -> "HTML5 player error."
                    100 -> "This song is unavailable or removed."
                    101, 150 -> "Embedded playback restricted by artist."
                    else -> "YouTube playback error ($code)."
                }
                listener.onWebPlayerError(code, msg)
            }
        }
    }

    private fun buildPlayerHtml(): String = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <meta name="referrer" content="strict-origin-when-cross-origin" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              overflow: hidden;
              background: #000000;
            }
            #player {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ytPlayer = null;
            var progressTimer = null;

            function startPolling() {
              stopPolling();
              progressTimer = setInterval(function() {
                if (ytPlayer && typeof ytPlayer.getCurrentTime === 'function') {
                  try {
                    var cur = ytPlayer.getCurrentTime() || 0;
                    var dur = ytPlayer.getDuration() || 0;
                    AlvaBridge.onProgress(cur, dur);
                  } catch (e) {}
                }
              }, 220);
            }

            function stopPolling() {
              if (progressTimer !== null) {
                clearInterval(progressTimer);
                progressTimer = null;
              }
            }

            function onYouTubeIframeAPIReady() {
              ytPlayer = new YT.Player('player', {
                height: '100%',
                width: '100%',
                playerVars: {
                  autoplay: 1,
                  controls: 0,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  iv_load_policy: 3,
                  disablekb: 1,
                  fs: 0,
                  origin: 'https://com.alva.music'
                },
                events: {
                  onReady: function() {
                    AlvaBridge.onReady();
                  },
                  onStateChange: function(event) {
                    var state = event.data;
                    AlvaBridge.onStateChange(state);
                    if (state === 1) {
                      startPolling();
                    } else if (state === 2 || state === 0) {
                      stopPolling();
                      try {
                        AlvaBridge.onProgress(ytPlayer.getCurrentTime() || 0, ytPlayer.getDuration() || 0);
                      } catch (e) {}
                    }
                  },
                  onError: function(event) {
                    stopPolling();
                    AlvaBridge.onError(event.data || -1);
                  }
                }
              });
            }

            window.alvaLoad = function(videoId) {
              if (ytPlayer && typeof ytPlayer.loadVideoById === 'function') {
                ytPlayer.loadVideoById({ videoId: videoId, startSeconds: 0 });
                ytPlayer.playVideo();
              }
            };
            window.alvaPlay = function() {
              if (ytPlayer && typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
            };
            window.alvaPause = function() {
              if (ytPlayer && typeof ytPlayer.pauseVideo === 'function') ytPlayer.pauseVideo();
            };
            window.alvaStop = function() {
              stopPolling();
              if (ytPlayer && typeof ytPlayer.stopVideo === 'function') ytPlayer.stopVideo();
            };
            window.alvaSeek = function(sec) {
              if (ytPlayer && typeof ytPlayer.seekTo === 'function') ytPlayer.seekTo(sec, true);
            };
            window.alvaSetVolume = function(vol) {
              if (ytPlayer && typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(vol);
            };
          </script>
        </body>
        </html>
    """.trimIndent()

    companion object {
        private const val TAG = "AlvaWebPlayerHost"
        private const val BASE_URL = "https://com.alva.music/"
        private const val MOBILE_SAFE_UA =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
    }
}

@Composable
fun AlvaHiddenWebHost(
    host: AlvaWebPlayerHost,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = {
            host.detachFromParent()
            host.webView
        },
        update = { view ->
            if (view !== host.webView) {
                host.detachFromParent()
            }
        },
        modifier = modifier
    )
}
