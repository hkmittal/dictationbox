package com.dictationbox.app.flavor

import android.app.Application
import android.util.Log
import com.dictationbox.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration

/** play flavor: Firebase sign-in and RevenueCat purchases. The github flavor has a no-op twin. */
object FlavorServices {

    private const val TAG = "FlavorServices"

    fun onAppCreate(app: Application) {
        FirebaseApp.initializeApp(app)
        Log.i(TAG, "Firebase initialized")

        // Only while Pro is visible; otherwise no billing SDK traffic at all.
        if (BuildConfig.SHOW_PRO) {
            Purchases.logLevel = if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.ERROR
            Purchases.configure(
                PurchasesConfiguration.Builder(
                    context = app,
                    apiKey = BuildConfig.REVENUECAT_API_KEY
                ).build()
            )
            Log.i(TAG, "RevenueCat configured")
        }
    }

    fun isSignedIn(): Boolean = FirebaseAuth.getInstance().currentUser != null
}
