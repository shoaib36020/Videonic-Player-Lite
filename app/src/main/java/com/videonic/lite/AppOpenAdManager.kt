package com.videonic.lite

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.appopen.AppOpenAd.AppOpenAdLoadCallback

internal class AppOpenAdManager(private val activity: ComponentActivity) {
    private var canRequestAds = false
    private var isLoading = false
    private var isShowing = false
    private var shouldShowOnForeground = false
    private var appOpenAd: AppOpenAd? = null

    fun setCanRequestAds(canRequestAds: Boolean) {
        val becameEligible = canRequestAds && !this.canRequestAds
        this.canRequestAds = canRequestAds
        if (canRequestAds) {
            if (becameEligible &&
                activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            ) {
                shouldShowOnForeground = true
            }
            loadAd()
        } else {
            shouldShowOnForeground = false
            appOpenAd = null
        }
    }

    fun onAppForegrounded() {
        if (!canRequestAds || isShowing) return
        shouldShowOnForeground = true
        appOpenAd = null
        showIfAvailable()
    }

    fun onActivityResumed() {
        if (shouldShowOnForeground) showIfAvailable()
    }

    private fun loadAd() {
        if (!canRequestAds || isLoading || appOpenAd != null) return
        isLoading = true
        Log.i(TAG, "Loading a fresh app open ad")
        AppOpenAd.load(
            activity,
            APP_OPEN_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    isLoading = false
                    appOpenAd = ad
                    Log.i(TAG, "App open ad loaded")
                    if (shouldShowOnForeground &&
                        activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    ) {
                        showIfAvailable()
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    Log.w(TAG, "App open ad failed to load: $error")
                }
            }
        )
    }

    private fun showIfAvailable() {
        val ad = appOpenAd
        if (ad == null) {
            loadAd()
            return
        }
        if (!shouldShowOnForeground || isShowing || activity.isFinishing || activity.isDestroyed ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            return
        }

        appOpenAd = null
        isShowing = true
        shouldShowOnForeground = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowing = false
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "App open ad failed to show: $error")
                isShowing = false
                loadAd()
            }
        }
        ad.show(activity)
    }

    private companion object {
        const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-9502684653604048/5219097613"
        const val TAG = "AppOpenAd"
    }
}
