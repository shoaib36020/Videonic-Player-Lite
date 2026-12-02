package com.videonic.lite

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

@Composable
internal fun AdMobBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val adSize = remember(context, maxWidth) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                context,
                maxWidth.value.toInt().coerceAtLeast(1)
            )
        }
        val retryHandler = remember(context, adSize) { Handler(Looper.getMainLooper()) }
        val retryAttempts = remember(context, adSize) { intArrayOf(0) }
        val retryTask = remember(context, adSize) { arrayOfNulls<Runnable>(1) }
        val disposed = remember(context, adSize) { booleanArrayOf(false) }
        val adView = remember(context, adSize) {
            AdView(context).also { view ->
                view.adUnitId = LIVE_BANNER_ID
                view.setAdSize(adSize)
                view.adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        Log.i(TAG, "Banner ad loaded")
                        retryAttempts[0] = 0
                        retryTask[0]?.let(retryHandler::removeCallbacks)
                        retryTask[0] = null
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "Banner ad failed to load: $error")
                        if (disposed[0] || retryAttempts[0] >= MAX_LOAD_RETRIES) return
                        retryAttempts[0]++
                        val retry = Runnable {
                            retryTask[0] = null
                            if (!disposed[0]) view.loadAd(AdRequest.Builder().build())
                        }
                        retryTask[0]?.let(retryHandler::removeCallbacks)
                        retryTask[0] = retry
                        retryHandler.postDelayed(retry, RETRY_DELAY_MS)
                    }
                }
                view.loadAd(AdRequest.Builder().build())
            }
        }

        DisposableEffect(adView, lifecycleOwner) {
            disposed[0] = false
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                adView.resume()
            }
            onDispose {
                disposed[0] = true
                retryTask[0]?.let(retryHandler::removeCallbacks)
                retryTask[0] = null
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        AndroidView(
            factory = { adView },
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { adSize.getHeightInPixels(context).toDp() }),
            onRelease = { it.destroy() }
        )
    }
}

private const val LIVE_BANNER_ID = "ca-app-pub-9502684653604048/7924724372"
private const val MAX_LOAD_RETRIES = 2
private const val RETRY_DELAY_MS = 60_000L
private const val TAG = "AdMobBanner"
