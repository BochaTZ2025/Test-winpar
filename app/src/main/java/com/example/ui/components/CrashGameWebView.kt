package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.CasinoWagerReceipt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

private class WebViewRefHolder(var instance: WebView? = null)

private fun soundStorageKeyForAsset(assetFileName: String): String = when {
    assetFileName.contains("jetx") -> "jetx_sound_v1"
    assetFileName.contains("roulette") -> "royal_roulette_sound_v1"
    assetFileName.contains("wheel") -> "lucky_wheel_sound_v1"
    assetFileName.contains("blackjack") -> "vip_bj_sound_v1"
    assetFileName.contains("lion") -> "safari_lion_sound_v1"
    assetFileName.contains("fruits") -> "fruit_fiesta_sound_v1"
    assetFileName.contains("golden7") -> "golden777_sound_v1"
    else -> "aviator_sound_enabled_v1"
}

private class CasinoJsBridge(
    private val scope: CoroutineScope,
    private val mainHandler: Handler,
    private val holder: WebViewRefHolder,
    private val signedInProvider: () -> Boolean,
    private val onPlaceWager: suspend (stake: Double, note: String) -> Result<CasinoWagerReceipt>,
    private val onRefundWager: suspend (wagerId: String, stake: Double) -> Result<Double>,
    private val onSettleWager: suspend (wagerId: String, stake: Double, payout: Double, multiplier: Double, summary: String) -> Result<Double>,
    private val onOpenAuth: () -> Unit,
    private val onOpenDeposit: () -> Unit,
    private val onShowToast: (String) -> Unit
) {
    private fun resolveToJs(reqId: String, payload: JSONObject) {
        val reqQuoted = JSONObject.quote(reqId)
        val jsonStr = payload.toString()
        mainHandler.post {
            val wv = holder.instance ?: return@post
            if (wv.tag == "destroyed") return@post
            wv.evaluateJavascript(
                "try{if(window.__casinoBridgeResolve){window.__casinoBridgeResolve($reqQuoted,$jsonStr);}}catch(e){}",
                null
            )
        }
    }

    private fun errorPayload(err: Throwable?): JSONObject {
        val raw = err?.message ?: "Transaction failed"
        val code = when {
            raw.startsWith("AUTH_REQUIRED:") -> "NO_AUTH"
            raw.startsWith("LOW_BALANCE:") -> "LOW_BALANCE"
            raw.startsWith("LIMIT:") -> "LIMIT"
            else -> "ERROR"
        }
        val cleanMsg = raw.substringAfter(":", raw)
        return JSONObject().apply {
            put("ok", false)
            put("code", code)
            put("error", cleanMsg)
        }
    }

    @JavascriptInterface
    fun placeWager(reqId: String, stake: Double, note: String?) {
        if (!signedInProvider()) {
            resolveToJs(
                reqId,
                JSONObject().apply {
                    put("ok", false)
                    put("code", "NO_AUTH")
                    put("error", "Sign in to play with real money")
                }
            )
            mainHandler.post {
                onShowToast("Sign in to place real-money bets")
                onOpenAuth()
            }
            return
        }
        scope.launch {
            val res = onPlaceWager(stake, note.orEmpty())
            val receipt = res.getOrNull()
            if (receipt != null) {
                resolveToJs(
                    reqId,
                    JSONObject().apply {
                        put("ok", true)
                        put("wagerId", receipt.wagerId)
                        put("balance", receipt.balance)
                        put("currency", receipt.currency)
                    }
                )
            } else {
                val payload = errorPayload(res.exceptionOrNull())
                resolveToJs(reqId, payload)
                if (payload.optString("code") == "LOW_BALANCE") {
                    mainHandler.post {
                        onShowToast("Insufficient balance — tap + Deposit")
                    }
                }
            }
        }
    }

    @JavascriptInterface
    fun refundWager(reqId: String, wagerId: String?, stake: Double) {
        if (!signedInProvider()) {
            resolveToJs(reqId, JSONObject().apply { put("ok", false); put("code", "NO_AUTH") })
            return
        }
        scope.launch {
            val res = onRefundWager(wagerId.orEmpty(), stake)
            val bal = res.getOrNull()
            if (bal != null) {
                resolveToJs(reqId, JSONObject().apply { put("ok", true); put("balance", bal) })
            } else {
                resolveToJs(reqId, errorPayload(res.exceptionOrNull()))
            }
        }
    }

    @JavascriptInterface
    fun settleWager(
        reqId: String,
        wagerId: String?,
        stake: Double,
        payout: Double,
        multiplier: Double,
        summary: String?
    ) {
        if (!signedInProvider()) {
            resolveToJs(reqId, JSONObject().apply { put("ok", false); put("code", "NO_AUTH") })
            return
        }
        scope.launch {
            val res = onSettleWager(wagerId.orEmpty(), stake, payout, multiplier, summary.orEmpty())
            val bal = res.getOrNull()
            if (bal != null) {
                resolveToJs(reqId, JSONObject().apply { put("ok", true); put("balance", bal); put("payout", payout) })
            } else {
                resolveToJs(reqId, errorPayload(res.exceptionOrNull()))
            }
        }
    }

    @JavascriptInterface
    fun openDeposit() {
        mainHandler.post {
            if (signedInProvider()) onOpenDeposit() else onOpenAuth()
        }
    }

    @JavascriptInterface
    fun openLogin() {
        mainHandler.post { onOpenAuth() }
    }

    @JavascriptInterface
    fun showToast(message: String?) {
        val msg = message?.trim().orEmpty()
        if (msg.isNotEmpty()) {
            mainHandler.post { onShowToast(msg) }
        }
    }
}

private fun pushWalletStateToWebView(
    view: WebView,
    balance: Double,
    currency: String,
    signedIn: Boolean,
    minStake: Double,
    maxStake: Double,
    maxPayout: Double
) {
    val safeBal = if (balance.isFinite()) String.format(Locale.US, "%.2f", balance) else "0.00"
    val curQuoted = JSONObject.quote(currency)
    val minS = String.format(Locale.US, "%.0f", minStake)
    val maxS = String.format(Locale.US, "%.0f", maxStake)
    val maxP = String.format(Locale.US, "%.0f", maxPayout)
    view.evaluateJavascript(
        "try{if(window.syncCasinoWallet){window.syncCasinoWallet($safeBal,$curQuoted,$signedIn,$minS,$maxS,$maxP);}}catch(e){}",
        null
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CrashGameWebView(
    assetFileName: String,
    backgroundColorHex: String,
    soundEnabled: Boolean,
    signedIn: Boolean = false,
    walletBalance: Double = 0.0,
    currency: String = "TZS",
    minStake: Double = 100.0,
    maxStake: Double = 1_000_000.0,
    maxPayout: Double = 50_000_000.0,
    onPlaceWager: suspend (stake: Double, note: String) -> Result<CasinoWagerReceipt> = { _, _ ->
        Result.failure(IllegalStateException("AUTH_REQUIRED:Sign in required"))
    },
    onRefundWager: suspend (wagerId: String, stake: Double) -> Result<Double> = { _, _ ->
        Result.failure(IllegalStateException("AUTH_REQUIRED:Sign in required"))
    },
    onSettleWager: suspend (wagerId: String, stake: Double, payout: Double, multiplier: Double, summary: String) -> Result<Double> = { _, _, _, _, _ ->
        Result.failure(IllegalStateException("AUTH_REQUIRED:Sign in required"))
    },
    onOpenAuth: () -> Unit = {},
    onOpenDeposit: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    testTag: String = "crash_game_webview"
) {
    val assetUrl = remember(assetFileName) { "file:///android_asset/$assetFileName" }
    val soundKey = remember(assetFileName) { soundStorageKeyForAsset(assetFileName) }
    val latestSound by rememberUpdatedState(soundEnabled)
    val latestSignedIn by rememberUpdatedState(signedIn)
    val latestBalance by rememberUpdatedState(walletBalance)
    val latestCurrency by rememberUpdatedState(currency)
    val latestMinStake by rememberUpdatedState(minStake)
    val latestMaxStake by rememberUpdatedState(maxStake)
    val latestMaxPayout by rememberUpdatedState(maxPayout)
    val latestPlaceWager by rememberUpdatedState(onPlaceWager)
    val latestRefundWager by rememberUpdatedState(onRefundWager)
    val latestSettleWager by rememberUpdatedState(onSettleWager)
    val latestOpenAuth by rememberUpdatedState(onOpenAuth)
    val latestOpenDeposit by rememberUpdatedState(onOpenDeposit)
    val latestToast by rememberUpdatedState(onShowToast)

    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val holder = remember { WebViewRefHolder() }

    val jsBridge = remember(assetFileName) {
        CasinoJsBridge(
            scope = scope,
            mainHandler = mainHandler,
            holder = holder,
            signedInProvider = { latestSignedIn },
            onPlaceWager = { s, n -> latestPlaceWager(s, n) },
            onRefundWager = { id, s -> latestRefundWager(id, s) },
            onSettleWager = { id, s, p, m, sum -> latestSettleWager(id, s, p, m, sum) },
            onOpenAuth = { latestOpenAuth() },
            onOpenDeposit = { latestOpenDeposit() },
            onShowToast = { latestToast(it) }
        )
    }

    var reloadEpoch by remember(assetFileName) { mutableIntStateOf(0) }
    var recoveryAttempts by remember(assetFileName) { mutableIntStateOf(0) }
    var rendererFailed by remember(assetFileName) { mutableStateOf(false) }
    var pageLoaded by remember(assetFileName, reloadEpoch) { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, assetFileName, reloadEpoch) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = holder.instance ?: return@LifecycleEventObserver
            if (wv.tag == "destroyed") return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    wv.resumeTimers()
                    wv.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    wv.onPause()
                    wv.pauseTimers()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(soundEnabled, soundKey, pageLoaded, reloadEpoch) {
        val wv = holder.instance ?: return@LaunchedEffect
        if (pageLoaded && wv.tag != "destroyed") {
            wv.evaluateJavascript(
                "try{localStorage.setItem('$soundKey', '$soundEnabled');if(window.setCasinoSound){window.setCasinoSound($soundEnabled);}}catch(e){}",
                null
            )
        }
    }

    LaunchedEffect(walletBalance, currency, signedIn, minStake, maxStake, maxPayout, pageLoaded, reloadEpoch) {
        val wv = holder.instance ?: return@LaunchedEffect
        if (pageLoaded && wv.tag != "destroyed") {
            pushWalletStateToWebView(wv, walletBalance, currency, signedIn, minStake, maxStake, maxPayout)
        }
    }

    if (rendererFailed) {
        Box(
            modifier = modifier
                .background(ComposeColor(Color.parseColor(backgroundColorHex)))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Game renderer paused",
                    style = MaterialTheme.typography.titleMedium,
                    color = ComposeColor.White
                )
                Button(
                    onClick = {
                        recoveryAttempts = 0
                        rendererFailed = false
                        reloadEpoch += 1
                    },
                    modifier = Modifier.testTag("${testTag}_retry_btn")
                ) {
                    Text("Reload Game")
                }
            }
        }
        return
    }

    key(assetFileName, reloadEpoch) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    // Pure 2D Canvas games: software layer avoids SwiftShader/AwDrawFn GPU functor crashes
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    setBackgroundColor(Color.parseColor(backgroundColorHex))
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        runCatching {
                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                        }
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        allowFileAccess = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    addJavascriptInterface(jsBridge, "AndroidCasinoBridge")
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (view == null || view.tag == "destroyed") return
                            pageLoaded = true
                            val s = latestSound
                            view.evaluateJavascript(
                                "try{localStorage.setItem('$soundKey', '$s');if(window.setCasinoSound){window.setCasinoSound($s);}}catch(e){}",
                                null
                            )
                            pushWalletStateToWebView(
                                view = view,
                                balance = latestBalance,
                                currency = latestCurrency,
                                signedIn = latestSignedIn,
                                minStake = latestMinStake,
                                maxStake = latestMaxStake,
                                maxPayout = latestMaxPayout
                            )
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            if (view != null && view.tag != "destroyed") {
                                view.tag = "destroyed"
                                if (holder.instance === view) {
                                    holder.instance = null
                                }
                                runCatching {
                                    view.stopLoading()
                                    view.onPause()
                                    view.webChromeClient = null
                                }
                                mainHandler.post {
                                    runCatching {
                                        view.removeAllViews()
                                        view.destroy()
                                    }
                                }
                            }
                            mainHandler.post {
                                pageLoaded = false
                                if (recoveryAttempts < 3) {
                                    recoveryAttempts += 1
                                    reloadEpoch += 1
                                } else {
                                    rendererFailed = true
                                }
                            }
                            return true
                        }
                    }
                    holder.instance = this
                    resumeTimers()
                    onResume()
                    loadUrl(assetUrl)
                }
            },
            onRelease = { wv ->
                if (holder.instance === wv) {
                    holder.instance = null
                }
                mainHandler.post { pageLoaded = false }
                if (wv.tag == "destroyed") return@AndroidView
                wv.tag = "destroyed"
                runCatching {
                    wv.stopLoading()
                    wv.onPause()
                    wv.pauseTimers()
                    wv.loadUrl("about:blank")
                    wv.webChromeClient = null
                }
                mainHandler.post {
                    runCatching {
                        wv.clearHistory()
                        wv.removeAllViews()
                        wv.destroy()
                    }
                }
            },
            modifier = modifier.testTag(testTag)
        )
    }
}
