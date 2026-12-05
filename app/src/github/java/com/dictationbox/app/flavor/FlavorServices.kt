package com.dictationbox.app.flavor

import android.app.Application

/** github flavor: no Google services, no sign-in, no purchases. */
object FlavorServices {

    fun onAppCreate(app: Application) = Unit

    fun isSignedIn(): Boolean = false
}
