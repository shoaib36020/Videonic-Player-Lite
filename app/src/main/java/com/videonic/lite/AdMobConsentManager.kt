package com.videonic.lite

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class AdMobConsentManager(private val activity: ComponentActivity) {
    var canRequestAds by mutableStateOf(false)
        private set

    var privacyOptionsRequired by mutableStateOf(false)
        private set

    private val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val appOpenAdManager = AppOpenAdManager(activity)
    private var initializationStarted = false
    private var sdkInitialized = false

    fun onAppForegrounded() {
        appOpenAdManager.onAppForegrounded()
    }

    fun onActivityResumed() {
        appOpenAdManager.onActivityResumed()
    }

    fun requestConsent() {
        consentInformation.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                updatePrivacyOptionsRequirement()
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) {
                        Log.w(TAG, "Unable to load or show the consent form: $error")
                    }
                    updateAdEligibility()
                }
            },
            { error ->
                Log.w(TAG, "Unable to update consent information: $error")
                updatePrivacyOptionsRequirement()
                updateAdEligibility()
            }
        )
    }

    fun showPrivacyOptions() {
        if (!privacyOptionsRequired) return
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) {
                Log.w(TAG, "Unable to show privacy options: $error")
            }
            updatePrivacyOptionsRequirement()
            updateAdEligibility()
        }
    }

    private fun updatePrivacyOptionsRequirement() {
        privacyOptionsRequired =
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun updateAdEligibility() {
        if (!consentInformation.canRequestAds()) {
            canRequestAds = false
            appOpenAdManager.setCanRequestAds(false)
        } else if (sdkInitialized) {
            canRequestAds = true
            appOpenAdManager.setCanRequestAds(true)
        } else {
            initializeAds()
        }
    }

    private fun initializeAds() {
        if (initializationStarted || activity.isFinishing || activity.isDestroyed) return
        initializationStarted = true
        activity.lifecycleScope.launch(Dispatchers.IO) {
            MobileAds.initialize(activity) {
                activity.runOnUiThread {
                    sdkInitialized = true
                    val eligible = consentInformation.canRequestAds()
                    canRequestAds = eligible
                    appOpenAdManager.setCanRequestAds(eligible)
                }
            }
        }
    }

    private companion object {
        const val TAG = "AdMobConsent"
    }
}
