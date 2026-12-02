package com.videonic.lite

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.AdChoicesView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

@Composable
internal fun NativeVideoAdCard() {
    val context = LocalContext.current
    val nativeAdState = remember { mutableStateOf<NativeAd?>(null) }
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.toArgb()
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val accentColor = MaterialTheme.colorScheme.primary.toArgb()

    DisposableEffect(context) {
        var disposed = false
        val retryHandler = Handler(Looper.getMainLooper())
        var retryAttempts = 0
        var retryTask: Runnable? = null
        lateinit var loader: AdLoader
        loader = AdLoader.Builder(context, LIVE_NATIVE_AD_ID)
            .forNativeAd { nativeAd ->
                if (disposed) {
                    nativeAd.destroy()
                } else {
                    Log.i(TAG, "Native ad loaded")
                    retryAttempts = 0
                    retryTask?.let(retryHandler::removeCallbacks)
                    retryTask = null
                    nativeAdState.value?.destroy()
                    nativeAdState.value = nativeAd
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Native ad failed to load: $error")
                    if (disposed || retryAttempts >= MAX_LOAD_RETRIES) return
                    retryAttempts++
                    val retry = Runnable {
                        retryTask = null
                        if (!disposed) loader.loadAd(AdRequest.Builder().build())
                    }
                    retryTask?.let(retryHandler::removeCallbacks)
                    retryTask = retry
                    retryHandler.postDelayed(retry, RETRY_DELAY_MS)
                }
            })
            .build()
        loader.loadAd(AdRequest.Builder().build())

        onDispose {
            disposed = true
            retryTask?.let(retryHandler::removeCallbacks)
            retryTask = null
            nativeAdState.value?.destroy()
            nativeAdState.value = null
        }
    }

    val nativeAd = nativeAdState.value
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (nativeAd == null) 96.dp else 180.dp)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (nativeAd == null) {
                Text("Ad", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                AndroidView(
                    factory = {
                        createNativeAdView(
                            context,
                            nativeAd,
                            surfaceColor,
                            textColor,
                            accentColor
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun createNativeAdView(
    context: Context,
    ad: NativeAd,
    surfaceColor: Int,
    textColor: Int,
    accentColor: Int
): NativeAdView {
    val nativeAdView = NativeAdView(context)
    val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(14), context.dp(12), context.dp(14), context.dp(12))
        background = GradientDrawable().apply {
            setColor(surfaceColor)
            cornerRadius = context.dp(16).toFloat()
        }
    }

    val header = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val adLabel = TextView(context).apply {
        text = "Ad"
        setTextColor(AndroidColor.WHITE)
        textSize = 11f
        setPadding(context.dp(7), context.dp(4), context.dp(7), context.dp(4))
        background = GradientDrawable().apply {
            setColor(accentColor)
            cornerRadius = context.dp(6).toFloat()
        }
    }
    val advertiser = TextView(context).apply {
        text = ad.advertiser ?: ad.store.orEmpty()
        setTextColor(textColor)
        textSize = 12f
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    val adChoices = AdChoicesView(context)
    header.addView(adLabel, LinearLayout.LayoutParams(-2, -2))
    header.addView(advertiser, LinearLayout.LayoutParams(0, -2, 1f).apply {
        marginStart = context.dp(8)
    })
    header.addView(adChoices, LinearLayout.LayoutParams(context.dp(30), context.dp(30)))
    content.addView(header, LinearLayout.LayoutParams(-1, -2))

    val mainContent = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, context.dp(10), 0, context.dp(8))
    }
    val icon = ImageView(context).apply {
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon?.drawable == null) View.GONE else View.VISIBLE
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    mainContent.addView(icon, LinearLayout.LayoutParams(context.dp(48), context.dp(48)).apply {
        marginEnd = context.dp(10)
    })
    val textContent = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    val headline = TextView(context).apply {
        text = ad.headline
        setTextColor(textColor)
        textSize = 16f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        maxLines = 2
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    textContent.addView(headline, LinearLayout.LayoutParams(-1, -2))
    val body = TextView(context).apply {
        text = ad.body
        setTextColor(textColor)
        textSize = 13f
        maxLines = 3
        ellipsize = android.text.TextUtils.TruncateAt.END
        visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
    }
    textContent.addView(body, LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = context.dp(4)
    })
    mainContent.addView(textContent, LinearLayout.LayoutParams(0, -2, 1f))
    content.addView(mainContent, LinearLayout.LayoutParams(-1, -2))

    val media = MediaView(context).apply {
        visibility = if (ad.mediaContent == null) View.GONE else View.VISIBLE
    }
    content.addView(media, LinearLayout.LayoutParams(-1, context.dp(150)).apply {
        bottomMargin = context.dp(8)
    })

    val callToAction = Button(context).apply {
        text = ad.callToAction
        isAllCaps = false
        visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
    }
    content.addView(callToAction, LinearLayout.LayoutParams(-1, -2))

    nativeAdView.addView(content, FrameLayout.LayoutParams(-1, -2))
    nativeAdView.headlineView = headline
    nativeAdView.bodyView = body
    nativeAdView.advertiserView = advertiser
    nativeAdView.iconView = icon
    nativeAdView.mediaView = media
    nativeAdView.callToActionView = callToAction
    nativeAdView.adChoicesView = adChoices
    nativeAdView.setNativeAd(ad)
    return nativeAdView
}

private fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

private const val LIVE_NATIVE_AD_ID = "ca-app-pub-9502684653604048/4712062662"
private const val MAX_LOAD_RETRIES = 2
private const val RETRY_DELAY_MS = 60_000L
private const val TAG = "NativeVideoAd"
