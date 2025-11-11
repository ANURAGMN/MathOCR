package com.example.eduappocr.core

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import kotlin.let

// function to handle interstitial ads
@Composable
fun InterstitialAdHandler(
    context: Context,
    adUnitId: String,
    showAdTrigger: Boolean,
    onDismiss: () -> Unit,
) {
    var interstitialAd by remember { mutableStateOf<InterstitialAd?>(null) }

    //launch effect to load the ad
    LaunchedEffect(Unit) {
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            context,
            adUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    //launch effect to show the ad when triggered
    LaunchedEffect(showAdTrigger, interstitialAd) {
        if (showAdTrigger && interstitialAd != null) {
            val activity = context as? Activity
            interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    onDismiss()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    onDismiss()
                }
            }
            activity?.let {
                interstitialAd?.show(it)
            } ?: onDismiss()
        }
    }
}